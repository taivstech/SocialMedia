package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.mapper.PostMapper;
import com.taivs.socialmedia.models.HashtagPopularity;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.repositories.HashtagPopularityRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.SearchHistoryRepository;
import com.taivs.socialmedia.services.ContentRecommendationClient;
import com.taivs.socialmedia.services.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/discover")
@RequiredArgsConstructor
@Slf4j
public class DiscoverController {

    private final RecommendationService recommendationService;
    private final ContentRecommendationClient contentRecommendationClient;
    private final PostRepository postRepository;
    private final HashtagPopularityRepository hashtagPopularityRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final PostMapper postMapper;

    /**
     * Discover feed — personalized recommended posts for the user.
     * GET /api/discover?size=20
     */
    @GetMapping
    public ApiResponse<List<PostResponse>> getDiscoverFeed(
            @RequestParam(value = "size", defaultValue = "20") int size) {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        log.info("Discover feed for user: {}, size: {}", userId, size);

        List<Post> posts = recommendationService.getRecommendedFeed(userId, size);
        List<PostResponse> responses = postMapper.toPostResponses(posts, userId);

        return ApiResponse.<List<PostResponse>>builder()
                .result(responses)
                .build();
    }

    /**
     * Trending hashtags.
     * GET /api/discover/trending-hashtags?limit=20
     */
    @GetMapping("/trending-hashtags")
    public ApiResponse<List<Map<String, Object>>> getTrendingHashtags(
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        List<HashtagPopularity> hashtags = hashtagPopularityRepository.findTopTrending(PageRequest.of(0, limit));

        List<Map<String, Object>> result = hashtags.stream()
                .map(h -> Map.<String, Object>of(
                        "hashtag", h.getHashtag(),
                        "usageCount", h.getUsageCount(),
                        "engagementScore", h.getEngagementScore()
                ))
                .toList();

        return ApiResponse.<List<Map<String, Object>>>builder()
                .result(result)
                .build();
    }

    /**
     * Recent search history for the current user.
     * GET /api/discover/search-history?limit=10
     */
    @GetMapping("/search-history")
    public ApiResponse<List<String>> getSearchHistory(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        List<String> history = searchHistoryRepository.findRecentSearchQueriesByUserId(userId, limit);

        return ApiResponse.<List<String>>builder()
                .result(history)
                .build();
    }

    /**
     * Posts similar to a given post (content-based).
     * GET /api/discover/similar/{postId}?limit=10
     */
    @GetMapping("/similar/{postId}")
    public ApiResponse<List<PostResponse>> getSimilarPosts(
            @PathVariable UUID postId,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        List<UUID> similarIds = contentRecommendationClient.getSimilarPosts(postId, limit);
        if (similarIds.isEmpty()) {
            return ApiResponse.<List<PostResponse>>builder()
                    .result(List.of())
                    .build();
        }

        Map<UUID, Post> postMap = postRepository.findAllById(similarIds)
                .stream().collect(Collectors.toMap(Post::getId, p -> p));
        List<Post> posts = similarIds.stream()
                .map(postMap::get)
                .filter(Objects::nonNull)
                .toList();

        return ApiResponse.<List<PostResponse>>builder()
                .result(postMapper.toPostResponses(posts, userId))
                .build();
    }
}
