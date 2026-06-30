package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.CommentService;
import com.taivs.socialmedia.dtos.request.CommentRequest;
import com.taivs.socialmedia.dtos.response.CommentResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.models.Comment;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.CommentRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.utils.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EngagementTrackingService engagementTrackingService;
    private final DateTimeFormatter dateTimeFormatter;
    private final com.taivs.socialmedia.repositories.CommentLikeRepository commentLikeRepository;

    @Transactional
    public CommentResponse createComment(CommentRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("User {} creating comment on post {}", userId, request.getPostId());

        User user = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        Post post = postRepository.findById(request.getPostId())
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        Comment parent = null;
        if (request.getParentCommentId() != null) {
            parent = commentRepository.findById(request.getParentCommentId())
                    .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));
            if (parent.getParent() != null && parent.getParent().getParent() != null) parent = parent.getParent();
        }

        Comment comment = Comment.builder()
                .post(post)
                .user(user)
                .parent(parent)
                .content(request.getContent())
                .replyCount(0)
                .likesCount(0)
                .isEdited(false)
                .build();

        comment = commentRepository.save(comment);

        if (parent == null) {
            postRepository.incrementCommentsCount(post.getId());
        } else {
            commentRepository.incrementReplyCount(parent.getId());
        }

        // Track engagement for recommendation system
        engagementTrackingService.trackEngagement(userUuid, post.getId(), "comment");
        
        log.info("Comment created successfully: {}", comment.getId());

        if (!post.getAuthor().getId().equals(userUuid)) {
            notificationService.createNotification(
                    post.getAuthor().getId(),
                    "NEW_COMMENT",
                    "New Comment",
                    user.getUsername() + " commented on your post",
                    "POST",
                    post.getId(),
                    userUuid);
        }

        if (parent != null && !parent.getUser().getId().equals(userUuid)) {
            notificationService.createNotification(
                    parent.getUser().getId(),
                    "NEW_REPLY",
                    "New Reply",
                    user.getUsername() + " replied to your comment",
                    "COMMENT",
                    comment.getId(),
                    userUuid);
        }

        return mapToCommentResponse(comment, userUuid);
    }

    @Transactional
    public CommentResponse updateComment(UUID commentId, CommentRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("User {} updating comment {}", userId, commentId);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        if (!comment.getUser().getId().equals(userUuid)) {
            throw new AppException(ErrorCode.COMMENT_NOT_OWNED);
        }

        comment.setContent(request.getContent());
        comment.setIsEdited(true);
        
        comment = commentRepository.save(comment);
        
        log.info("Comment updated successfully: {}", commentId);

        return mapToCommentResponse(comment, userUuid);
    }

    @Transactional
    public void deleteComment(UUID commentId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("User {} deleting comment {}", userId, commentId);

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        if (!comment.getUser().getId().equals(userUuid)) {
            throw new AppException(ErrorCode.COMMENT_NOT_OWNED);
        }

        if (comment.getParent() == null) {
            postRepository.decrementCommentsCount(comment.getPost().getId());
        } else {
            commentRepository.decrementReplyCount(comment.getParent().getId());
        }

        commentRepository.delete(comment);
        
        log.info("Comment deleted successfully: {}", commentId);
    }

    public PageResponse<CommentResponse> getComments(UUID postId, int page, int size) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Getting comments for post: {}, page: {}, size: {}", postId, page, size);

        postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        // Frontend uses 0-based pages, Spring Data expects 0-based
        Pageable pageable = PageRequest.of(page, size);
        Page<Comment> commentPage = commentRepository.findByPostIdAndParentIsNullOrderByCreatedAtDesc(postId, pageable);

        return PageResponse.<CommentResponse>builder()
                .currentPage(page)
                .pageSize(size)
                .totalPages(commentPage.getTotalPages())
                .totalElements(commentPage.getTotalElements())
                .data(commentPage.getContent().stream()
                        .map(comment -> mapToCommentResponse(comment, userUuid))
                        .toList())
                .build();
    }

    public PageResponse<CommentResponse> getReplies(UUID commentId, int page, int size) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Getting replies for comment: {}, page: {}, size: {}", commentId, page, size);

        commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        // Frontend uses 0-based pages, Spring Data expects 0-based
        Pageable pageable = PageRequest.of(page, size);
        Page<Comment> replyPage = commentRepository.findByParentIdOrderByCreatedAtAsc(commentId, pageable);

        return PageResponse.<CommentResponse>builder()
                .currentPage(page)
                .pageSize(size)
                .totalPages(replyPage.getTotalPages())
                .totalElements(replyPage.getTotalElements())
                .data(replyPage.getContent().stream()
                        .map(reply -> mapToCommentResponse(reply, userUuid))
                        .toList())
                .build();
    }

    public CommentResponse getComment(UUID commentId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));

        return mapToCommentResponse(comment, userUuid);
    }

    private CommentResponse mapToCommentResponse(Comment comment, UUID currentUserId) {
        User user = comment.getUser();
        
        return CommentResponse.builder()
                .id(comment.getId())
                .postId(comment.getPost().getId())
                .parentCommentId(comment.getParent() != null ? comment.getParent().getId() : null)
                .userId(user.getId())
                .username(user.getUsername())
                .userAvatar(user.getProfilePicture())
                .userName(user.getFullName())
                .content(comment.getContent())
                .replyCount(comment.getReplyCount())
                .likesCount(comment.getLikesCount() != null ? comment.getLikesCount() : 0)
                .isEdited(comment.getIsEdited())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .timeAgo(dateTimeFormatter.format(comment.getCreatedAt()))
                .isOwner(comment.getUser().getId().equals(currentUserId))
                .isLiked(commentLikeRepository.existsByCommentIdAndUserId(comment.getId(), currentUserId))
                .build();
    }
}



