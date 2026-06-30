package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.services.LikeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/posts/{postId}/likes")
@RequiredArgsConstructor
@Slf4j
public class LikeController {

    private final LikeService likeService;

    /**
     * Like a post
     * POST /api/posts/{postId}/likes
     */
    @PostMapping
    public ApiResponse<Void> likePost(@PathVariable UUID postId) {
        log.info("Like post request: {}", postId);
        
        likeService.likePost(postId);
        
        return ApiResponse.<Void>builder()
                .message("Post liked successfully")
                .build();
    }

    /**
     * Unlike a post
     * DELETE /api/posts/{postId}/likes
     */
    @DeleteMapping
    public ApiResponse<Void> unlikePost(@PathVariable UUID postId) {
        log.info("Unlike post request: {}", postId);
        
        likeService.unlikePost(postId);
        
        return ApiResponse.<Void>builder()
                .message("Post unliked successfully")
                .build();
    }

    /**
     * Get like count for a post
     * GET /api/posts/{postId}/likes/count
     */
    @GetMapping("/count")
    public ApiResponse<Map<String, Long>> getLikeCount(@PathVariable UUID postId) {
        log.info("Get like count request for post: {}", postId);
        
        long count = likeService.getLikeCount(postId);
        
        return ApiResponse.<Map<String, Long>>builder()
                .result(Map.of("like_count", count))
                .build();
    }
}

