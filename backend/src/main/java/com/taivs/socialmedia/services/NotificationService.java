package com.taivs.socialmedia.services;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import com.taivs.socialmedia.dtos.response.NotificationResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.models.Notification;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.NotificationRepository;
import com.taivs.socialmedia.repositories.UserRepository;

public interface NotificationService {
    public void createNotification( UUID userId, String type, String title, String message, String referenceType, UUID referenceId, UUID actorId);
    public PageResponse<NotificationResponse> getMyNotifications(int page, int size);
    public List<NotificationResponse> getUnreadNotifications();
    public long countUnread();
    public void markAsRead(UUID notificationId);
    public void markAllAsRead();
    public void deleteNotification(UUID notificationId);
}
