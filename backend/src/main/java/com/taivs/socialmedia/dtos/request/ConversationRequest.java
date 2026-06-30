package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.ConversationType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationRequest {
    
    @NotNull(message = "Conversation type is required")
    @JsonProperty("conversation_type")
    private ConversationType type; // DIRECT or GROUP

    @JsonProperty("participant_ids")
    private List<UUID> participantIds; // For DIRECT: 1 user, For GROUP: multiple users
    
    private String name; // For GROUP conversations

    @JsonProperty("avatar_url")
    private String avatarUrl; // For GROUP conversations
}

