package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.MessageRequest;
import com.taivs.socialmedia.dtos.websocket.ChatMessagePayload;
import com.taivs.socialmedia.dtos.websocket.TypingPayload;
import com.taivs.socialmedia.services.MessageService;
import com.taivs.socialmedia.services.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;

import java.security.Principal;
import java.util.Collections;
import java.util.UUID;

@Controller
@RequiredArgsConstructor
@Slf4j
public class WebSocketController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final PresenceService presenceService;

    @MessageMapping("/chat/{conversationId}")
    public void handleSendMessage(
            @DestinationVariable UUID conversationId,
            @Payload ChatMessagePayload payload,
            Principal principal
    ) {
        if (principal == null || !StringUtils.hasText(principal.getName())) {
            log.warn("WebSocket sendMessage rejected: missing principal");
            return;
        }
        if (payload == null || !StringUtils.hasText(payload.getContent())) {
            log.warn("WebSocket sendMessage rejected: empty content");
            return;
        }

        // Build MessageRequest expected by existing MessageService logic
        MessageRequest request = MessageRequest.builder()
                .conversationId(conversationId)
                .messageText(payload.getContent())
                .attachments(Collections.emptyMap())
                .build();

        // MessageService will persist & broadcast to /topic/conversation/{id}
        messageService.sendMessage(request, principal.getName());
    }

    @MessageMapping("/chat/{conversationId}/typing")
    public void handleTyping(
            @DestinationVariable UUID conversationId,
            @Payload TypingPayload payload,
            Principal principal
    ) {
        if (principal == null || !StringUtils.hasText(principal.getName())) {
            log.warn("WebSocket typing rejected: missing principal");
            return;
        }
        boolean isTyping = payload != null && Boolean.TRUE.equals(payload.getIsTyping());

        messagingTemplate.convertAndSend(
                "/topic/conversation/" + conversationId + "/typing",
                TypingPayload.builder()
                        .userId(principal.getName())
                        .isTyping(isTyping)
                        .build()
        );
    }

    @MessageMapping("/heartbeat")
    public void handleHeartbeat(Principal principal) {
        if (principal == null || !StringUtils.hasText(principal.getName())) {
            log.warn("WebSocket heartbeat rejected: missing principal");
            return;
        }
        
        try {
            UUID userId = UUID.fromString(principal.getName());
            presenceService.updateHeartbeat(userId);
            log.trace("Heartbeat received from user: {}", userId);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid userId in heartbeat: {}", principal.getName());
        }
    }
    @MessageMapping("/online-users")
    public void handleRequestOnlineUsers(Principal principal) {
        if (principal == null || !StringUtils.hasText(principal.getName())) {
            log.warn("WebSocket online-users snapshot rejected: missing principal");
            return;
        }
        messagingTemplate.convertAndSend("/topic/online-users", presenceService.getVisibleOnlineUsers());
    }
}

