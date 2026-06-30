package com.taivs.socialmedia.services.impl;


import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.models.*;
import com.taivs.socialmedia.enums.VisibilityPost;
import com.taivs.socialmedia.repositories.*;
import com.taivs.socialmedia.services.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationServiceImpl implements RecommendationService {
    
    private final PostRepository postRepository;
    private final FollowRepository followRepository;
    private final EngagementEventRepository engagementEventRepository;
    private final PostEngagementSummaryRepository postEngagementSummaryRepository;
    private final PostRecommendationScoreRepository postRecommendationScoreRepository;
    private final UserEngagementSummaryRepository userEngagementSummaryRepository;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    private final ContentRecommendationClient contentRecommendationClient;
    
    @Value("${recommendation.in-network-ratio:0.6}")
    private double inNetworkRatio; // 60% in-network, 40% out-of-network
    
    @Value("${recommendation.cache-ttl-minutes:30}")
    private long cacheTtlMinutes;
    
    // Scoring weights
    private static final double WEIGHT_POPULARITY = 0.3;
    private static final double WEIGHT_QUALITY = 0.3;
    private static final double WEIGHT_RECENCY = 0.2;
    private static final double WEIGHT_PERSONALIZATION = 0.2;
    
    /**
     * Get recommended feed for a user
     * Combines in-network posts (60%) and out-of-network posts (40%)
     */
    @Transactional(readOnly = true)
    @Override
    public List<Post> getRecommendedFeed(UUID userId, int pageSize) {
        String cacheKey = "feed:" + userId;
        
        // Try to get from cache first
        String cachedFeed = getFromCacheSafely(cacheKey);
        if (cachedFeed != null && !cachedFeed.isEmpty()) {
            log.debug("Returning cached feed for user: {}", userId);
            List<UUID> postIds = parsePostIdsFromCache(cachedFeed);
            // Batch-fetch all posts in one query — avoids N individual SELECTs (N+1 fix)
            Map<UUID, Post> postMap = postRepository.findAllById(postIds)
                    .stream().collect(Collectors.toMap(Post::getId, p -> p));
            return postIds.stream()
                    .map(postMap::get)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());
        }
        
        log.info("Generating recommendation feed for user: {}, pageSize: {}", userId, pageSize);

        // Try ML-based recommendations from Python service first
        List<UUID> mlPostIds = contentRecommendationClient.getRecommendations(userId, pageSize);
        if (!mlPostIds.isEmpty()) {
            log.info("Got {} ML recommendations from Python service", mlPostIds.size());
            Map<UUID, Post> postMap = postRepository.findAllById(mlPostIds)
                    .stream().collect(Collectors.toMap(Post::getId, p -> p));
            List<Post> mlPosts = mlPostIds.stream()
                    .map(postMap::get)
                    .filter(Objects::nonNull)
                    .filter(post -> canViewPost(userId, post))
                    .collect(Collectors.toList());

            if (!mlPosts.isEmpty()) {
                cacheRecommendedFeed(cacheKey, mlPosts);
                return mlPosts;
            }
        }

        // Fallback: rule-based scoring
        log.info("ML service unavailable or empty, using rule-based scoring");
        
        // Get in-network posts (from people user follows)
        int inNetworkSize = (int) Math.ceil(pageSize * inNetworkRatio);
        List<Post> inNetworkPosts = getInNetworkPosts(userId, inNetworkSize);
        log.debug("In-network posts count: {}", inNetworkPosts.size());
        
        // Get out-of-network posts
        int outOfNetworkSize = pageSize - inNetworkPosts.size();
        List<Post> outOfNetworkPosts = getOutOfNetworkPosts(userId, outOfNetworkSize);
        log.debug("Out-of-network posts count: {}", outOfNetworkPosts.size());
        
        // Combine and sort by recommendation score
        List<Post> combinedFeed = new ArrayList<>(inNetworkPosts);
        combinedFeed.addAll(outOfNetworkPosts);
        
        // Cache the result
        cacheRecommendedFeed(cacheKey, combinedFeed);
        
        return combinedFeed;
    }
    
    /**
     * Get in-network posts (from followed users)
     */
    private List<Post> getInNetworkPosts(UUID userId, int limit) {
        // Get followed users
        List<UUID> followedUserIds = followRepository.findFollowedUserIdsByFollowerIdAndStatus(
            userId, 
            com.taivs.socialmedia.enums.FollowStatus.ACCEPTED
        );
        
        if (followedUserIds.isEmpty()) {
            followedUserIds.add(userId); // Include own posts
        } else {
            followedUserIds.add(userId); // Include own posts too
        }
        
        // Get recent posts from followed users with proper visibility filtering
        Pageable pageable = PageRequest.of(0, limit * 2); // Fetch more to account for filtering
        List<Post> posts = postRepository.findVisiblePostsFromFollowedAndSelf(userId, followedUserIds, pageable)
            .getContent();
        
        // Score and sort
        return scoreAndSortPosts(posts, userId).stream()
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Get out-of-network posts (from users not followed) — trending / popular public posts.
     *
     * Previously used postRepository.findAll(pageable) which did a full table scan
     * then filtered in Java.  Now uses a targeted JPQL query that pushes the author-
     * exclusion and visibility filter to the database.
     */
    private List<Post> getOutOfNetworkPosts(UUID userId, int limit) {
        List<UUID> followedUserIds = followRepository.findFollowedUserIdsByFollowerIdAndStatus(
            userId,
            com.taivs.socialmedia.enums.FollowStatus.ACCEPTED
        );

        // Exclude the user themselves and everyone they follow
        List<UUID> excludedIds = new ArrayList<>(followedUserIds);
        excludedIds.add(userId);

        // Fetch public posts not authored by followed/self — let DB do the filtering
        Pageable pageable = PageRequest.of(0, limit * 2); // small over-fetch for scoring
        List<Post> candidates = postRepository
                .findPublicPostsExcludingAuthors(VisibilityPost.PUBLIC, excludedIds, pageable)
                .getContent();

        return scoreAndSortPosts(candidates, userId).stream()
            .limit(limit)
            .collect(Collectors.toList());
    }
    
    /**
     * Score posts based on multiple factors
     */
    private List<Post> scoreAndSortPosts(List<Post> posts, UUID userId) {
        return posts.stream()
            .map(post -> {
                double score = calculatePostScore(post, userId);
                post.setRecommendationScore(score);
                return post;
            })
            .sorted((p1, p2) -> Double.compare(p2.getRecommendationScore(), p1.getRecommendationScore()))
            .collect(Collectors.toList());
    }
    
    /**
     * Calculate recommendation score for a post
     * Score = popularity * 0.3 + quality * 0.3 + recency * 0.2 + personalization * 0.2
     */
    private double calculatePostScore(Post post, UUID userId) {
        PostEngagementSummary engagement = postEngagementSummaryRepository.findByPostId(post.getId())
            .orElse(null);
        
        double popularityScore = calculatePopularityScore(engagement);
        double qualityScore = calculateQualityScore(post, engagement);
        double recencyScore = calculateRecencyScore(post);
        double personalizationScore = calculatePersonalizationScore(post, userId, engagement);
        
        double finalScore = 
            (popularityScore * WEIGHT_POPULARITY) +
            (qualityScore * WEIGHT_QUALITY) +
            (recencyScore * WEIGHT_RECENCY) +
            (personalizationScore * WEIGHT_PERSONALIZATION);
        
        log.debug("Post {} score breakdown: popularity={}, quality={}, recency={}, personalization={}, final={}",
            post.getId(), popularityScore, qualityScore, recencyScore, personalizationScore, finalScore);
        
        return finalScore;
    }
    
    /**
     * Popularity Score: Based on likes, comments, shares
     * Score = (likes + comments*2 + shares*3) / (max engagement + 1)
     */
    private double calculatePopularityScore(PostEngagementSummary engagement) {
        if (engagement == null) {
            return 0.0;
        }
        
        int likes = engagement.getLikeCount() != null ? engagement.getLikeCount() : 0;
        int comments = engagement.getCommentCount() != null ? engagement.getCommentCount() : 0;
        int shares = engagement.getShareCount() != null ? engagement.getShareCount() : 0;
        
        double engagement_score = likes + (comments * 2.0) + (shares * 3.0);
        return Math.log1p(engagement_score); // log(1 + score) to normalize
    }
    
    /**
     * Quality Score: Higher score for posts with good comment-to-like ratio
     * Penalize posts with many reports
     */
    private double calculateQualityScore(Post post, PostEngagementSummary engagement) {
        if (engagement == null) {
            return 1.0; // Default neutral score
        }
        
        int likes = engagement.getLikeCount() != null ? engagement.getLikeCount() : 0;
        int comments = engagement.getCommentCount() != null ? engagement.getCommentCount() : 0;
        int reports = engagement.getReportCount() != null ? engagement.getReportCount() : 0;
        
        // Comment to like ratio (good conversation = high quality)
        double commentLikeRatio = (likes > 0) ? ((double) comments / likes) : 0.0;
        double qualityScore = 1.0 + Math.log1p(commentLikeRatio);
        
        // Penalize reported content
        double reportPenalty = Math.max(0, 1.0 - (reports * 0.05));
        
        return qualityScore * reportPenalty;
    }
    
    /**
     * Recency Score: Newer posts score higher
     * Using exponential decay: e^(-days/half_life)
     */
    private double calculateRecencyScore(Post post) {
        Instant now = Instant.now();
        long daysSinceCreation = ChronoUnit.DAYS.between(post.getCreatedAt(), now);
        
        // Half-life of 3 days
        double halfLife = 3.0;
        double recencyScore = Math.exp(-daysSinceCreation / halfLife);
        
        return recencyScore;
    }
    
    /**
     * Personalization Score: Based on user's past engagement patterns
     * If user has engaged with posts from similar authors or similar topics, score higher
     */
    private double calculatePersonalizationScore(Post post, UUID userId, PostEngagementSummary engagement) {
        UserEngagementSummary userStats = userEngagementSummaryRepository.findByUserId(userId)
            .orElse(null);
        
        if (userStats == null) {
            return 0.5; // Default neutral score for new users
        }
        
        // Check if user has engaged with this author before
        List<EngagementEvent> userEngagementsWithAuthor = engagementEventRepository
            .findRecentUserEngagements(userId, 100);
        
        double authorEngagementRatio = userEngagementsWithAuthor.stream()
            .filter(e -> e.getPost().getAuthor().getId().equals(post.getAuthor().getId()))
            .count() / (double) (userEngagementsWithAuthor.size() + 1);
        
        // If post is very similar to posts user has liked, increase score
        double personalizationScore = 0.5 + (authorEngagementRatio * 0.5);
        
        return Math.min(personalizationScore, 1.0);
    }
    
    /**
     * Update recommendation scores for all posts (run periodically via scheduler).
     *
     * Previously called postRepository.findAll() which loaded the ENTIRE posts table
     * into heap memory in one shot.  Now processes posts in pages of SCORE_BATCH_SIZE
     * so heap usage is bounded regardless of table size.
     */
    private static final int SCORE_BATCH_SIZE = 200;

    @Transactional
    @Override
    public void updateAllRecommendationScores() {
        log.info("Starting paginated recommendation score update");
        int page = 0;
        int updated = 0;

        while (true) {
            Pageable pageable = PageRequest.of(page, SCORE_BATCH_SIZE);
            List<Post> posts = postRepository.findAll(pageable).getContent();
            if (posts.isEmpty()) break;

            for (Post post : posts) {
                PostRecommendationScore score = postRecommendationScoreRepository.findByPostId(post.getId())
                    .orElseGet(() -> PostRecommendationScore.builder()
                        .postId(post.getId())
                        .build());

                PostEngagementSummary engagement = postEngagementSummaryRepository.findByPostId(post.getId())
                    .orElse(null);

                if (engagement != null) {
                    score.setLikeCount(engagement.getLikeCount());
                    score.setCommentCount(engagement.getCommentCount());
                    score.setShareCount(engagement.getShareCount());

                    score.setPopularityScore(BigDecimal.valueOf(calculatePopularityScore(engagement)));
                    score.setQualityScore(BigDecimal.valueOf(calculateQualityScore(post, engagement)));
                    score.setEngagementScore(engagement.getEngagementScore());

                    double finalScore = (score.getPopularityScore().doubleValue() * WEIGHT_POPULARITY) +
                        (score.getQualityScore().doubleValue() * WEIGHT_QUALITY) +
                        (calculateRecencyScore(post) * WEIGHT_RECENCY);

                    score.setFinalScore(BigDecimal.valueOf(finalScore));
                    postRecommendationScoreRepository.save(score);
                    updated++;
                }
            }

            page++;
            log.debug("Score update progress: page={}, updatedSoFar={}", page, updated);
        }

        log.info("Recommendation score update complete: {} posts updated across {} pages", updated, page);
    }
    
    /**
     * Cache recommended feed in Redis
     */
    private void cacheRecommendedFeed(String key, List<Post> posts) {
        String postIds = posts.stream()
            .map(p -> p.getId().toString())
            .collect(Collectors.joining(","));

        if (setCacheSafely(key, postIds)) {
            log.debug("Cached feed for key: {}, size: {}", key, posts.size());
        }
    }

    private String getFromCacheSafely(String key) {
        try {
            return redisTemplate.opsForValue().get(key);
        } catch (RedisConnectionFailureException ex) {
            log.warn("Redis unavailable when reading key '{}', fallback to DB", key);
            return null;
        }
    }

    private boolean setCacheSafely(String key, String value) {
        try {
            redisTemplate.opsForValue().set(key, value);
            redisTemplate.expire(key, java.time.Duration.ofMinutes(cacheTtlMinutes));
            return true;
        } catch (RedisConnectionFailureException ex) {
            log.warn("Redis unavailable when writing key '{}', skipping cache write", key);
            return false;
        }
    }
    
    /**
     * Parse post IDs from cache
     */
    private List<UUID> parsePostIdsFromCache(String cachedData) {
        return Arrays.stream(cachedData.split(","))
            .map(UUID::fromString)
            .collect(Collectors.toList());
    }

    private boolean canViewPost(UUID viewerId, Post post) {
        UUID authorId = post.getAuthor().getId();
        if (viewerId != null && viewerId.equals(authorId)) {
            return true;
        }

        // 1. Post-level visibility
        if (post.getVisibility() == VisibilityPost.PRIVATE) {
            return false;
        }

        if (post.getVisibility() == VisibilityPost.FRIEND) {
            boolean viewerFollowsAuthor = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    viewerId, authorId, com.taivs.socialmedia.enums.FollowStatus.ACCEPTED);
            boolean authorFollowsViewer = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    authorId, viewerId, com.taivs.socialmedia.enums.FollowStatus.ACCEPTED);
            if (!viewerFollowsAuthor || !authorFollowsViewer) {
                return false;
            }
        }

        // 2. Profile-level privacy
        User author = post.getAuthor();
        boolean isPrivate = Boolean.TRUE.equals(author.getIsPrivate());
        if (isPrivate) {
            return followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    viewerId, authorId, com.taivs.socialmedia.enums.FollowStatus.ACCEPTED);
        }

        return true;
    }
}

