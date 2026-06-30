package com.taivs.socialmedia.services.impl;


import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.models.*;
import com.taivs.socialmedia.repositories.*;
import com.taivs.socialmedia.services.EngagementTrackingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EngagementTrackingServiceImpl implements EngagementTrackingService {
    
    private final EngagementEventRepository engagementEventRepository;
    private final UserEngagementSummaryRepository userEngagementSummaryRepository;
    private final PostEngagementSummaryRepository postEngagementSummaryRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final StringRedisTemplate redisTemplate;
    
    /**
     * Track an engagement event (like, comment, share, report, block)
     */
    @Transactional
    @Override
    public void trackEngagement(UUID userId, UUID postId, String eventType) {
        log.info("Tracking engagement: user={}, post={}, type={}", userId, postId, eventType);
        
        // Check if engagement already exists (to prevent duplicates for certain event types)
        if (isPersistentEventType(eventType)) {
            Optional<EngagementEvent> existing = engagementEventRepository
                .findByUserIdAndPostIdAndEventType(userId, postId, eventType);
            if (existing.isPresent()) {
                log.debug("Engagement already exists: user={}, post={}, type={}", userId, postId, eventType);
                return;
            }
        }
        
        // Create engagement event
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new RuntimeException("User not found: " + userId));
        Post post = postRepository.findById(postId)
            .orElseThrow(() -> new RuntimeException("Post not found: " + postId));
        
        EngagementEvent event = EngagementEvent.builder()
            .user(user)
            .post(post)
            .eventType(eventType)
            .build();
        
        engagementEventRepository.save(event);
        
        // Update engagement summaries
        updatePostEngagementSummary(postId, eventType);
        updateUserEngagementSummary(userId, eventType);
        
        // Invalidate feed cache so the user sees fresh recommendations
        invalidateFeedCache(userId);
    }
    
    /**
     * Remove an engagement event
     */
    @Transactional
    @Override
    public void removeEngagement(UUID userId, UUID postId, String eventType) {
        log.info("Removing engagement: user={}, post={}, type={}", userId, postId, eventType);
        
        Optional<EngagementEvent> event = engagementEventRepository
            .findByUserIdAndPostIdAndEventType(userId, postId, eventType);
        
        if (event.isPresent()) {
            engagementEventRepository.delete(event.get());
            
            // Update summaries
            updatePostEngagementSummary(postId, eventType, true);
            updateUserEngagementSummary(userId, eventType, true);
            
            invalidateFeedCache(userId);
        }
    }
    
    /**
     * Update post engagement summary
     */
    @Transactional
    @Override
    public void updatePostEngagementSummary(UUID postId, String eventType) {
        updatePostEngagementSummary(postId, eventType, false);
    }
    
    /**
     * Update post engagement summary (with decrement option)
     */
    @Transactional
    @Override
    public void updatePostEngagementSummary(UUID postId, String eventType, boolean decrement) {
        PostEngagementSummary summary = postEngagementSummaryRepository.findByPostId(postId)
            .orElseGet(() -> PostEngagementSummary.builder()
                .postId(postId)
                .build());
        
        int increment = decrement ? -1 : 1;
        
        switch (eventType.toLowerCase()) {
            case "like":
                summary.setLikeCount((summary.getLikeCount() != null ? summary.getLikeCount() : 0) + increment);
                break;
            case "comment":
                summary.setCommentCount((summary.getCommentCount() != null ? summary.getCommentCount() : 0) + increment);
                break;
            case "share":
                summary.setShareCount((summary.getShareCount() != null ? summary.getShareCount() : 0) + increment);
                break;
            case "report":
                summary.setReportCount((summary.getReportCount() != null ? summary.getReportCount() : 0) + increment);
                break;
            case "view":
                summary.setViewCount((summary.getViewCount() != null ? summary.getViewCount() : 0) + increment);
                break;
        }
        
        // Calculate engagement score = (likes + comments*2 + shares*3) / max(1)
        Integer likes = summary.getLikeCount() != null ? summary.getLikeCount() : 0;
        Integer comments = summary.getCommentCount() != null ? summary.getCommentCount() : 0;
        Integer shares = summary.getShareCount() != null ? summary.getShareCount() : 0;
        
        double engagementScore = (likes + (comments * 2.0) + (shares * 3.0));
        summary.setEngagementScore(BigDecimal.valueOf(engagementScore));
        
        postEngagementSummaryRepository.save(summary);
        log.debug("Updated post engagement summary: postId={}, likes={}, comments={}, shares={}, score={}",
            postId, likes, comments, shares, engagementScore);
    }
    
    /**
     * Update user engagement summary
     */
    @Transactional
    @Override
    public void updateUserEngagementSummary(UUID userId, String eventType) {
        updateUserEngagementSummary(userId, eventType, false);
    }
    
    /**
     * Update user engagement summary (with decrement option)
     */
    @Transactional
    @Override
    public void updateUserEngagementSummary(UUID userId, String eventType, boolean decrement) {
        UserEngagementSummary summary = userEngagementSummaryRepository.findByUserId(userId)
            .orElseGet(() -> UserEngagementSummary.builder()
                .userId(userId)
                .build());
        
        int increment = decrement ? -1 : 1;
        
        switch (eventType.toLowerCase()) {
            case "like":
                summary.setTotalLikesMade((summary.getTotalLikesMade() != null ? summary.getTotalLikesMade() : 0) + increment);
                break;
            case "comment":
                summary.setTotalComments((summary.getTotalComments() != null ? summary.getTotalComments() : 0) + increment);
                break;
            case "share":
                summary.setTotalShares((summary.getTotalShares() != null ? summary.getTotalShares() : 0) + increment);
                break;
        }
        
        userEngagementSummaryRepository.save(summary);
    }
    
    /**
     * Get user engagement stats
     */
    @Override
    public UserEngagementSummary getUserEngagementStats(UUID userId) {
        return userEngagementSummaryRepository.findByUserId(userId)
            .orElseGet(() -> UserEngagementSummary.builder()
                .userId(userId)
                .totalLikesMade(0)
                .totalComments(0)
                .totalShares(0)
                .totalPostsCreated(0)
                .build());
    }
    
    /**
     * Get post engagement stats
     */
    @Override
    public PostEngagementSummary getPostEngagementStats(UUID postId) {
        return postEngagementSummaryRepository.findByPostId(postId)
            .orElseGet(() -> PostEngagementSummary.builder()
                .postId(postId)
                .likeCount(0)
                .commentCount(0)
                .shareCount(0)
                .reportCount(0)
                .viewCount(0)
                .build());
    }
    
    /**
     * Count user engagements in the last N days
     */
    @Override
    public long countUserEngagementsInLastDays(UUID userId, int days) {
        Instant since = Instant.now().minus(days, ChronoUnit.DAYS);
        return engagementEventRepository.countUserEngagementSince(userId, "like", since)
            + engagementEventRepository.countUserEngagementSince(userId, "comment", since)
            + engagementEventRepository.countUserEngagementSince(userId, "share", since);
    }
    
    /**
     * Check if event type is persistent (should not allow duplicates)
     */
    private boolean isPersistentEventType(String eventType) {
        return eventType.equalsIgnoreCase("like") || 
               eventType.equalsIgnoreCase("share") ||
               eventType.equalsIgnoreCase("block") ||
               eventType.equalsIgnoreCase("report");
    }

    private void invalidateFeedCache(UUID userId) {
        try {
            redisTemplate.delete("feed:" + userId);
        } catch (Exception e) {
            log.warn("Failed to invalidate feed cache for user {}: {}", userId, e.getMessage());
        }
    }
}

