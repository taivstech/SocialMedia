package com.taivs.socialmedia.dtos.websocket;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TypingPayload {
    @JsonProperty("user_id")
    private String userId;

    @JsonProperty("is_typing")
    private Boolean isTyping;
}

