package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.ConversationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationResponse {
    private UUID id;
    private ConversationType type;
    private String name;

    @JsonProperty("avatar_url")
    private String avatarUrl;

    @JsonProperty("last_message_text")
    private String lastMessageText;

    @JsonProperty("last_message_at")
    private Instant lastMessageAt;
    private List<ParticipantInfo> participants;
    @JsonProperty("created_at")
    private Instant createdAt;
    @JsonProperty("updated_at")
    private Instant updatedAt;
    
    @JsonProperty("unread_count")
    private Long unreadCount;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParticipantInfo {

        @JsonProperty("user_id")
        private UUID userId;
        private String username;
        private String avatar;
        private String name; // firstName + lastName
        @JsonProperty("is_muted")
        private Boolean isMuted;
        @JsonProperty("last_seen_at")
        private Instant lastSeenAt;
    }
}

