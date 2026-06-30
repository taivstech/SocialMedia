package com.taivs.socialmedia.services;

import com.taivs.socialmedia.models.PostEngagementSummary;
import com.taivs.socialmedia.models.UserEngagementSummary;

import java.util.UUID;

public interface EngagementTrackingService {
    void trackEngagement(UUID userId, UUID postId, String eventType);

    void removeEngagement(UUID userId, UUID postId, String eventType);

    void updatePostEngagementSummary(UUID postId, String eventType);

    void updatePostEngagementSummary(UUID postId, String eventType, boolean decrement);

    void updateUserEngagementSummary(UUID userId, String eventType);

    void updateUserEngagementSummary(UUID userId, String eventType, boolean decrement);

    UserEngagementSummary getUserEngagementStats(UUID userId);

    PostEngagementSummary getPostEngagementStats(UUID postId);

    long countUserEngagementsInLastDays(UUID userId, int days);
}