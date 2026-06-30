package com.taivs.socialmedia.config;

import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.services.PresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketEventListener {

    private final PresenceService presenceService;
    private final UserRepository userRepository;

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectEvent event) {
        StompHeaderAccessor sha = StompHeaderAccessor.wrap(event.getMessage());
        String userIdStr = null;

        // Prefer Principal set by STOMP CONNECT (ChannelInterceptor)
        if (sha.getUser() != null) {
            userIdStr = sha.getUser().getName();
        } else if (sha.getSessionAttributes() != null && sha.getSessionAttributes().get("userId") != null) {
            userIdStr = sha.getSessionAttributes().get("userId").toString();
        }

        if (userIdStr != null) {
            try {
                UUID userId = UUID.fromString(userIdStr);
                // Respect user's visibility preference from DB (default true)
                boolean showOnline = userRepository.findById(userId)
                        .map(u -> Boolean.TRUE.equals(u.getShowOnline()))
                        .orElse(true);
                // Seed preference cache + mark connected
                presenceService.setVisibilityPreference(userId, showOnline);
                presenceService.userConnected(userId);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid userId on WebSocket connect: {}", userIdStr);
            }
        }
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor sha = StompHeaderAccessor.wrap(event.getMessage());
        String userIdStr = null;
        if (sha.getUser() != null) {
            userIdStr = sha.getUser().getName();
        } else if (sha.getSessionAttributes() != null && sha.getSessionAttributes().get("userId") != null) {
            userIdStr = sha.getSessionAttributes().get("userId").toString();
        }

        if (userIdStr != null) {
            try {
                UUID userId = UUID.fromString(userIdStr);
                presenceService.userDisconnected(userId);
            } catch (IllegalArgumentException e) {
                log.warn("Invalid userId on WebSocket disconnect: {}", userIdStr);
            }
        }
    }
}

