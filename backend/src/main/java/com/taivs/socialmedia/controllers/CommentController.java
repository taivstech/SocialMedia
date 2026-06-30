package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.CommentRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.CommentResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.services.CommentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
@Slf4j
public class CommentController {

    private final CommentService commentService;

    /**
     * Create comment or reply
     * POST /api/comments
     */
    @PostMapping
    public ApiResponse<CommentResponse> createComment(@Valid @RequestBody CommentRequest request) {
        log.info("Create comment request");
        
        return ApiResponse.<CommentResponse>builder()
                .result(commentService.createComment(request))
                .message("Comment created successfully")
                .build();
    }

    /**
     * Get single comment
     * GET /api/comments/{commentId}
     */
    @GetMapping("/{commentId}")
    public ApiResponse<CommentResponse> getComment(@PathVariable UUID commentId) {
        log.info("Get comment request: {}", commentId);
        
        return ApiResponse.<CommentResponse>builder()
                .result(commentService.getComment(commentId))
                .build();
    }

    /**
     * Update comment
     * PUT /api/comments/{commentId}
     */
    @PutMapping("/{commentId}")
    public ApiResponse<CommentResponse> updateComment(
            @PathVariable UUID commentId,
            @Valid @RequestBody CommentRequest request) {
        log.info("Update comment request: {}", commentId);
        
        return ApiResponse.<CommentResponse>builder()
                .result(commentService.updateComment(commentId, request))
                .message("Comment updated successfully")
                .build();
    }

    /**
     * Delete comment
     * DELETE /api/comments/{commentId}
     */
    @DeleteMapping("/{commentId}")
    public ApiResponse<Void> deleteComment(@PathVariable UUID commentId) {
        log.info("Delete comment request: {}", commentId);
        
        commentService.deleteComment(commentId);
        
        return ApiResponse.<Void>builder()
                .message("Comment deleted successfully")
                .build();
    }

    /**
     * Get comments for a post (top-level only)
     * GET /api/comments/posts/{postId}?page=0&size=20
     */
    @GetMapping("/posts/{postId}")
    public ApiResponse<PageResponse<CommentResponse>> getComments(
            @PathVariable UUID postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("Get comments for post: {}, page: {}, size: {}", postId, page, size);
        
        return ApiResponse.<PageResponse<CommentResponse>>builder()
                .result(commentService.getComments(postId, page, size))
                .build();
    }

    /**
     * Get replies to a comment
     * GET /api/comments/{commentId}/replies?page=0&size=10
     */
    @GetMapping("/{commentId}/replies")
    public ApiResponse<PageResponse<CommentResponse>> getReplies(
            @PathVariable UUID commentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.info("Get replies for comment: {}, page: {}, size: {}", commentId, page, size);
        
        return ApiResponse.<PageResponse<CommentResponse>>builder()
                .result(commentService.getReplies(commentId, page, size))
                .build();
    }
}

