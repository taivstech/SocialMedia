package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageResponse {
    private UUID id;
    @JsonProperty("conversation_id")
    private UUID conversationId;
    @JsonProperty("sender_id")
    private UUID senderId;
    @JsonProperty("sender_username")
    private String senderUsername;
    @JsonProperty("sender_avatar")
    private String senderAvatar;
    @JsonProperty("sender_name")
    private String senderName; // firstName + lastName
    @JsonProperty("message_text")
    private String messageText;
    private Map<String, Object> attachments;
    @JsonProperty("is_edited")
    private Boolean isEdited;
    @JsonProperty("is_deleted")
    private Boolean isDeleted;
    @JsonProperty("reply_message_id")
    private UUID replyToMessageId;
    @JsonProperty("created_at")
    private Instant createdAt;
    @JsonProperty("updated_at")
    private Instant updatedAt;
    @JsonProperty("seen_at")
    private Instant seenAt;
    @JsonProperty("time_ago")
    private String timeAgo;  // Formatted time using Strategy Pattern
    
    // Extra info
    @JsonProperty("is_me")
    private Boolean isMe; // Is current user the sender?
}

