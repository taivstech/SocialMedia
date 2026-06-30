package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.services.CommentLikeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/comments/{commentId}/likes")
@RequiredArgsConstructor
@Slf4j
public class CommentLikeController {

    private final CommentLikeService commentLikeService;

    @PostMapping
    public ApiResponse<Void> likeComment(@PathVariable UUID commentId) {
        commentLikeService.likeComment(commentId);
        return ApiResponse.<Void>builder().message("Comment liked successfully").build();
    }

    @DeleteMapping
    public ApiResponse<Void> unlikeComment(@PathVariable UUID commentId) {
        commentLikeService.unlikeComment(commentId);
        return ApiResponse.<Void>builder().message("Comment unliked successfully").build();
    }
}

