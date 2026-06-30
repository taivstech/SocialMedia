package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.CommentLikeService;
import com.taivs.socialmedia.models.Comment;
import com.taivs.socialmedia.models.CommentLike;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.CommentLikeRepository;
import com.taivs.socialmedia.repositories.CommentRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentLikeServiceImpl implements CommentLikeService {

    private final CommentLikeRepository commentLikeRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public void likeComment(UUID commentId) {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        if (commentLikeRepository.existsByCommentIdAndUserId(commentId, userId)) {
            return; // already liked
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        CommentLike like = CommentLike.builder()
                .comment(comment)
                .user(user)
                .build();
        commentLikeRepository.save(like);

        commentRepository.incrementLikesCount(commentId);

        // notify comment owner (not self)
        if (comment.getUser() != null && !comment.getUser().getId().equals(userId)) {
            notificationService.createNotification(
                    comment.getUser().getId(),
                    "NEW_LIKE",
                    "New Like",
                    user.getUsername() + " liked your comment",
                    "COMMENT",
                    commentId,
                    userId
            );
        }
    }

    @Transactional
    public void unlikeComment(UUID commentId) {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        CommentLike like = commentLikeRepository.findByCommentIdAndUserId(commentId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        commentLikeRepository.delete(like);

        commentRepository.decrementLikesCount(commentId);
    }
}



