package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SharePostToUserRequest {

    @NotNull(message = "Target user ID is required")
    @JsonProperty("to_user_id")
    private UUID toUserId;

    @JsonProperty("message_text")
    private String messageText;
}

