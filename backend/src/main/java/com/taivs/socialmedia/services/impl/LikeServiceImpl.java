package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.LikeService;
import com.taivs.socialmedia.models.Like;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.LikeRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class LikeServiceImpl implements LikeService {

    private final LikeRepository likeRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final EngagementTrackingService engagementTrackingService;

    @Transactional
    public void likePost(UUID postId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("User {} liking post {}", userId, postId);

        // Check if post exists
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        // Check if already liked
        if (likeRepository.existsByPostIdAndUserId(postId, userUuid)) {
            log.warn("User {} already liked post {}", userId, postId);
            return; // Already liked, do nothing
        }

        // Get user
        User user = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Create like
        Like like = Like.builder()
                .post(post)
                .user(user)
                .reactionType("LIKE")
                .build();

        likeRepository.save(like);

        // Atomic update to prevent race condition on concurrent likes
        postRepository.incrementLikesCount(postId);
        
        log.info("User {} liked post {} successfully", userId, postId);

        // Track engagement for recommendation system
        engagementTrackingService.trackEngagement(userUuid, postId, "like");

        // Send notification to post author (if not liking own post)
        if (!post.getAuthor().getId().equals(userUuid)) {
            notificationService.createNotification(
                    post.getAuthor().getId(),
                    "NEW_LIKE",
                    "New Like",
                    user.getUsername() + " liked your post",
                    "POST",
                    postId,
                    userUuid);
        }
    }

    @Transactional
    public void unlikePost(UUID postId) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("User {} unliking post {}", userId, postId);

        // Check if post exists
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        // Find and delete like
        Like like = likeRepository.findByPostIdAndUserId(postId, userUuid)
                .orElseThrow(() -> {
                    log.warn("User {} has not liked post {}", userId, postId);
                    return new AppException(ErrorCode.INVALID_REQUEST);
                });

        likeRepository.delete(like);

        // Atomic update to prevent race condition on concurrent unlikes
        postRepository.decrementLikesCount(postId);

        // Remove engagement tracking
        engagementTrackingService.removeEngagement(userUuid, postId, "like");
        
        log.info("User {} unliked post {} successfully", userId, postId);
    }

    public boolean isLikedByUser(UUID postId, UUID userId) {
        return likeRepository.existsByPostIdAndUserId(postId, userId);
    }

    public long getLikeCount(UUID postId) {
        postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        return likeRepository.countByPostId(postId);
    }
}



