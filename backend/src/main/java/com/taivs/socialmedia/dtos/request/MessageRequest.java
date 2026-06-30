package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageRequest {
    
    @NotNull(message = "Conversation ID is required")
    @JsonProperty("conversation_id")
    private UUID conversationId;
    
    @NotBlank(message = "Message text cannot be empty")
    @JsonProperty("message_text")
    private String messageText;
    
    // TODO: Change to List<MessageAttachment> for type safety
    // Currently kept as Map for backward compatibility
    private Map<String, Object> attachments; // Optional: images, files, etc.

    @JsonProperty("reply_to_message_id")
    private UUID replyToMessageId; // Optional: for replying to a message
}

