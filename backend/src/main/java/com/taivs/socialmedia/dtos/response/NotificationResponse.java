package com.taivs.socialmedia.dtos.response;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationResponse {
    private UUID id;
    private String type;
    private String title;
    private String message;
    @JsonProperty("reference_type")
    private String referenceType;
    @JsonProperty("reference_id")
    private UUID referenceId;
    @JsonProperty("actor_id")
    private UUID actorId;
    @JsonProperty("actor_username")
    private String actorUsername;
    @JsonProperty("actor_avatar")
    private String actorAvatar;
    @JsonProperty("is_read")
    private Boolean isRead;
    @JsonProperty("read_at")
    private Instant readAt;
    @JsonProperty("created_at")
    private Instant createdAt;
}

