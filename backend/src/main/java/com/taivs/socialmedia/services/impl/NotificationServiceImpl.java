package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.NotificationService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.taivs.socialmedia.dtos.response.NotificationResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.models.Notification;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.NotificationRepository;
import com.taivs.socialmedia.repositories.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * NotificationService - Manages notifications with real-time WebSocket updates
 * 
 * Features:
 * - Create and broadcast notifications via WebSocket
 * - Get user notifications (all/unread)
 * - Mark as read
 * - Count unread notifications
 * 
 * Notification Types:
 * - NEW_POST: Someone you follow created a post
 * - NEW_COMMENT: Someone commented on your post
 * - NEW_LIKE: Someone liked your post/comment
 * - NEW_MESSAGE: New chat message
 * - NEW_FRIEND_REQUEST: Friend request received
 * - FRIEND_REQUEST_ACCEPTED: Friend request accepted
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Create and broadcast notification via WebSocket
     */
    @Transactional
    public void createNotification(
            UUID userId,
            String type,
            String title,
            String message,
            String referenceType,
            UUID referenceId,
            UUID actorId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        User actor = null;
        if (actorId != null) {
            actor = userRepository.findById(actorId)
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        }

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceType(referenceType);
        notification.setReferenceId(referenceId);
        notification.setActor(actor);
        notification.setIsRead(false);
        notification.setCreatedAt(Instant.now());

        notificationRepository.save(notification);

        // Broadcast to user via WebSocket
        NotificationResponse response = mapToResponse(notification);
        messagingTemplate.convertAndSendToUser(
                userId.toString(),
                "/queue/notifications",
                response);

        log.info("Notification created and sent to userId: {} via WebSocket", userId);
    }

    /**
     * Get all notifications for current user
     */
        public PageResponse<NotificationResponse> getMyNotifications(int page, int size) {
        UUID userId = getCurrentUserId();
        Pageable pageable = PageRequest.of(page, size);
        var notificationPage = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);

        List<NotificationResponse> notifications = notificationPage
                .stream()
                .map(this::mapToResponse)
            .collect(Collectors.toList());

        return PageResponse.<NotificationResponse>builder()
            .currentPage(notificationPage.getNumber())
            .pageSize(notificationPage.getSize())
            .totalPages(notificationPage.getTotalPages())
            .totalElements(notificationPage.getTotalElements())
            .data(notifications)
            .build();
    }

    /**
     * Get unread notifications for current user
     */
    public List<NotificationResponse> getUnreadNotifications() {
        UUID userId = getCurrentUserId();
        return notificationRepository.findUnreadByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Count unread notifications
     */
    public long countUnread() {
        UUID userId = getCurrentUserId();
        return notificationRepository.countUnreadByUserId(userId);
    }

    /**
     * Mark notification as read
     */
    @Transactional
    public void markAsRead(UUID notificationId) {
        UUID userId = getCurrentUserId();

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST, "Notification not found"));

        // Check if notification belongs to current user
        if (!notification.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        notification.setIsRead(true);
        notification.setReadAt(Instant.now());
        notificationRepository.save(notification);

        log.info("Notification {} marked as read by userId: {}", notificationId, userId);
    }

    /**
     * Mark all notifications as read
     */
    @Transactional
    public void markAllAsRead() {
        UUID userId = getCurrentUserId();
        int count = notificationRepository.markAllAsReadByUserId(userId);
        log.info("Marked {} notifications as read for userId: {}", count, userId);
    }

    /**
     * Delete notification
     */
    @Transactional
    public void deleteNotification(UUID notificationId) {
        UUID userId = getCurrentUserId();

        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST, "Notification not found"));

        if (!notification.getUser().getId().equals(userId)) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        notificationRepository.delete(notification);
        log.info("Notification {} deleted by userId: {}", notificationId, userId);
    }

    private UUID getCurrentUserId() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return UUID.fromString(userId);
    }

    private NotificationResponse mapToResponse(Notification notification) {
        User actor = notification.getActor();
        return NotificationResponse.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .message(notification.getMessage())
                .referenceType(notification.getReferenceType())
                .referenceId(notification.getReferenceId())
                .actorId(actor != null ? actor.getId() : null)
                .actorUsername(actor != null ? actor.getUsername() : null)
                .actorAvatar(actor != null ? actor.getProfilePicture() : null)
                .isRead(notification.getIsRead())
                .readAt(notification.getReadAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}



