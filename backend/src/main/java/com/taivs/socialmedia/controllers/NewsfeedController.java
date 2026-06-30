package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.mapper.PostMapper;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.services.NewsfeedService;
import com.taivs.socialmedia.services.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/newsfeed")
@RequiredArgsConstructor
@Slf4j
public class NewsfeedController {

    private final NewsfeedService newsfeedService;
    private final RecommendationService recommendationService;
    private final PostMapper postMapper;

    /**
     * Get newsfeed (posts from current user and friends)
     * GET /api/newsfeed?page=1&size=10
     */
    @GetMapping
    public ApiResponse<PageResponse<PostResponse>> getNewsfeed(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        log.info("Get newsfeed request, page: {}, size: {}", page, size);
        
        return ApiResponse.<PageResponse<PostResponse>>builder()
                .result(newsfeedService.getNewsfeed(page, size))
                .build();
    }

    /**
     * Get recommended feed (algorithmic, scored by engagement + recency + personalization)
     * GET /api/newsfeed/recommended?size=20
     */
    @GetMapping("/recommended")
    public ApiResponse<List<PostResponse>> getRecommendedFeed(
            @RequestParam(value = "size", defaultValue = "20") int size) {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        log.info("Get recommended feed for user: {}, size: {}", userId, size);

        List<Post> posts = recommendationService.getRecommendedFeed(userId, size);
        List<PostResponse> responses = postMapper.toPostResponses(posts, userId);

        return ApiResponse.<List<PostResponse>>builder()
                .result(responses)
                .build();
    }
}

