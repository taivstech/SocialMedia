package com.taivs.socialmedia.dtos.websocket;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessagePayload {
    private String content;
    private String type; // e.g., TEXT/IMAGE - currently not used but kept for compatibility
}

