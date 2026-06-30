package com.taivs.socialmedia.controllers;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.*;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.NotificationResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.services.NotificationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * NotificationController - REST API for notifications
 *
 * Real-time notifications are pushed via WebSocket (/user/queue/notifications).
 * This REST API is for fetching notification history (paginated).
 */
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * Get paginated notifications for current user.
     * GET /api/notifications?page=0&size=20
     */
    @GetMapping
    public ApiResponse<PageResponse<NotificationResponse>> getMyNotifications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("Get my notifications request page={} size={}", page, size);
        return ApiResponse.<PageResponse<NotificationResponse>>builder()
                .result(notificationService.getMyNotifications(page, size))
                .build();
    }

    /**
     * Get unread notifications
     * GET /api/notifications/unread
     */
    @GetMapping("/unread")
    public ApiResponse<List<NotificationResponse>> getUnreadNotifications() {
        log.info("Get unread notifications request");
        return ApiResponse.<List<NotificationResponse>>builder()
                .result(notificationService.getUnreadNotifications())
                .build();
    }

    /**
     * Count unread notifications
     * GET /api/notifications/unread/count
     */
    @GetMapping("/unread/count")
    public ApiResponse<Long> countUnread() {
        log.info("Count unread notifications request");
        return ApiResponse.<Long>builder()
                .result(notificationService.countUnread())
                .build();
    }

    /**
     * Mark notification as read
     * PUT /api/notifications/{id}/read
     */
    @PutMapping("/{id}/read")
    public ApiResponse<Void> markAsRead(@PathVariable UUID id) {
        log.info("Mark notification as read: {}", id);
        notificationService.markAsRead(id);
        return ApiResponse.<Void>builder()
                .message("Notification marked as read")
                .build();
    }

    /**
     * Mark all notifications as read
     * PUT /api/notifications/read-all
     */
    @PutMapping("/read-all")
    public ApiResponse<Void> markAllAsRead() {
        log.info("Mark all notifications as read");
        notificationService.markAllAsRead();
        return ApiResponse.<Void>builder()
                .message("All notifications marked as read")
                .build();
    }

}

