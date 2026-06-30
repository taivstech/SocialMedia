package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.FollowService;
import com.taivs.socialmedia.dtos.request.SendFollowRequestRequest;
import com.taivs.socialmedia.dtos.response.FollowRequestResponse;
import com.taivs.socialmedia.dtos.response.FollowUserResponse;
import com.taivs.socialmedia.models.Follow;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class FollowServiceImpl implements FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public void sendFollowRequest(SendFollowRequestRequest request) {
        UUID followerId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        UUID followedUserId = request.getFollowedUserId();

        if (followerId.equals(followedUserId)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        log.info("User {} sending follow request to {}", followerId, followedUserId);

        var existing = followRepository.findByFollowerIdAndFollowedUserId(followerId, followedUserId);
        if (existing.isPresent()) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        User followedUser = userRepository.findById(followedUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        boolean targetIsPrivate = Boolean.TRUE.equals(followedUser.getIsPrivate());

        Follow follow = Follow.builder()
                .follower(follower)
                .followedUser(followedUser)
                .status(targetIsPrivate ? FollowStatus.PENDING : FollowStatus.ACCEPTED)
                .requestedAt(Instant.now())
                .build();

        if (!targetIsPrivate) {
            // Public accounts: follow immediately (no request approval)
            follow.setRespondedAt(Instant.now());
        }

        followRepository.save(follow);

        // Notify receiver
        if (targetIsPrivate) {
            notificationService.createNotification(
                    followedUserId,
                    "FOLLOW_REQUEST",
                    "Follow Request",
                    follower.getUsername() + " requested to follow you",
                    "FOLLOW",
                    follow.getId(),
                    followerId
            );
        } else {
            notificationService.createNotification(
                    followedUserId,
                    "FOLLOW",
                    "New Follower",
                    follower.getUsername() + " started following you",
                    "FOLLOW",
                    follow.getId(),
                    followerId
            );
        }
    }

    @Transactional
    public void acceptFollowRequest(UUID followerUserId) {
        UUID currentUserId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Follow follow = followRepository.findByFollowerIdAndFollowedUserId(followerUserId, currentUserId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        if (follow.getStatus() != FollowStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        follow.setStatus(FollowStatus.ACCEPTED);
        follow.setRespondedAt(Instant.now());
        followRepository.save(follow);

        User accepter = userRepository.findById(currentUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        notificationService.createNotification(
                followerUserId,
                "FOLLOW_REQUEST_ACCEPTED",
                "Follow Request Accepted",
                accepter.getUsername() + " accepted your follow request",
                "FOLLOW",
                follow.getId(),
                currentUserId
        );
    }

    @Transactional
    public void rejectFollowRequest(UUID followerUserId) {
        UUID currentUserId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Follow follow = followRepository.findByFollowerIdAndFollowedUserId(followerUserId, currentUserId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        if (follow.getStatus() != FollowStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        followRepository.delete(follow);
    }

    @Transactional
    public void cancelFollowRequest(UUID followedUserId) {
        UUID followerId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Follow follow = followRepository.findByFollowerIdAndFollowedUserId(followerId, followedUserId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        if (follow.getStatus() != FollowStatus.PENDING) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        followRepository.delete(follow);
    }

    @Transactional
    public void unfollow(UUID followedUserId) {
        UUID followerId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        Follow follow = followRepository.findByFollowerIdAndFollowedUserId(followerId, followedUserId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        // Allow unfollow whether it was ACCEPTED or still PENDING
        followRepository.delete(follow);
    }

    /**
     * Remove a follower (the reverse of unfollow).
     * Current user is the followed user; followerUserId is the follower to remove.
     */
    @Transactional
    public void removeFollower(UUID followerUserId) {
        UUID currentUserId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());

        if (currentUserId.equals(followerUserId)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        Follow follow = followRepository.findByFollowerIdAndFollowedUserId(followerUserId, currentUserId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));

        // Remove relationship (whether ACCEPTED or anything else)
        followRepository.delete(follow);
    }

    public List<FollowUserResponse> getMyFollowing() {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        List<Follow> follows = followRepository.findByFollowerIdAndStatus(userId, FollowStatus.ACCEPTED);

        return follows.stream()
                .map(f -> toFollowUserResponse(f.getFollowedUser(), f.getRespondedAt() != null ? f.getRespondedAt() : f.getRequestedAt()))
                .collect(Collectors.toList());
    }

    public List<FollowUserResponse> getMyFollowers() {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        List<Follow> followers = followRepository.findByFollowedUserIdAndStatus(userId, FollowStatus.ACCEPTED);

        return followers.stream()
                .map(f -> toFollowUserResponse(f.getFollower(), f.getRespondedAt() != null ? f.getRespondedAt() : f.getRequestedAt()))
                .collect(Collectors.toList());
    }

    public List<FollowRequestResponse> getSentRequests() {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        return followRepository.findSentRequests(userId).stream()
                .map(f -> toFollowRequestResponse(f, f.getFollowedUser()))
                .collect(Collectors.toList());
    }

    public List<FollowRequestResponse> getReceivedRequests() {
        UUID userId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        return followRepository.findReceivedRequests(userId).stream()
                .map(f -> toFollowRequestResponse(f, f.getFollower()))
                .collect(Collectors.toList());
    }

    private FollowUserResponse toFollowUserResponse(User user, Instant followedAt) {
        return FollowUserResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .avatar(user.getProfilePicture())
                .name(user.getFullName())
                .followedAt(followedAt)
                .build();
    }

    private FollowRequestResponse toFollowRequestResponse(Follow follow, User otherUser) {
        return FollowRequestResponse.builder()
                .requestId(follow.getId())
                .userId(otherUser.getId())
                .username(otherUser.getUsername())
                .avatar(otherUser.getProfilePicture())
                .name(otherUser.getFullName())
                .status(follow.getStatus())
                .requestedAt(follow.getRequestedAt())
                .build();
    }
}



