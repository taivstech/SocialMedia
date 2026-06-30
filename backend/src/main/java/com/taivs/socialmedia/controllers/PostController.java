package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.PostCreationRequest;
import com.taivs.socialmedia.dtos.request.PostUpdateRequest;
import com.taivs.socialmedia.dtos.request.SharePostToUserRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.dtos.response.MessageResponse;
import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.services.MessageService;
import com.taivs.socialmedia.services.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/posts")
@RequiredArgsConstructor
@Slf4j
public class PostController {

    private final PostService postService;
    private final MessageService messageService;

    @PostMapping
    public ApiResponse<PostResponse> createPost(@Valid @RequestBody PostCreationRequest request) {
        log.info("Create post request");
        
        return ApiResponse.<PostResponse>builder()
                .result(postService.createPost(request))
                .message("Post created successfully")
                .build();
    }



    @GetMapping("/{postId}")
    public ApiResponse<PostResponse> getPost(@PathVariable UUID postId) {
        log.info("Get post request: {}", postId);
        
        return ApiResponse.<PostResponse>builder()
                .result(postService.getPost(postId))
                .build();
    }

    @PutMapping("/{postId}")
    public ApiResponse<PostResponse> updatePost(
            @PathVariable UUID postId,
            @Valid @RequestBody PostUpdateRequest request) {
        log.info("Update post request: {}", postId);
        
        return ApiResponse.<PostResponse>builder()
                .result(postService.updatePost(postId, request))
                .message("Post updated successfully")
                .build();
    }

    @DeleteMapping("/{postId}")
    public ApiResponse<Void> deletePost(@PathVariable UUID postId) {
        log.info("Delete post request: {}", postId);
        
        postService.deletePost(postId);
        
        return ApiResponse.<Void>builder()
                .message("Post deleted successfully")
                .build();
    }

    /**
     * Share post via DIRECT message (Instagram-style): send post link to a user.
     * POST /api/posts/{postId}/share
     */
    @PostMapping("/{postId}/share")
    public ApiResponse<MessageResponse> sharePostToUser(
            @PathVariable UUID postId,
            @Valid @RequestBody SharePostToUserRequest request) {
        return ApiResponse.<MessageResponse>builder()
                .result(messageService.sharePostToUser(postId, request))
                .message("Post shared successfully")
                .build();
    }

    @GetMapping("/my-posts")
    public ApiResponse<PageResponse<PostResponse>> getMyPosts(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        log.info("Get my posts request, page: {}, size: {}", page, size);
        
        return ApiResponse.<PageResponse<PostResponse>>builder()
                .result(postService.getMyPosts(page, size))
                .build();
    }

    @GetMapping("/users/{userId}")
    public ApiResponse<PageResponse<PostResponse>> getPostsOfUser(
            @PathVariable UUID userId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size) {
        log.info("Get posts of user: {}, page: {}, size: {}", userId, page, size);
        
        return ApiResponse.<PageResponse<PostResponse>>builder()
                .result(postService.getPostsOfUser(userId, page, size))
                .build();
    }
}

