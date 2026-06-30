package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.PresenceService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PresenceServiceImpl implements PresenceService {
    private final SimpMessagingTemplate messagingTemplate;
    private final Set<UUID> connectedUsers = ConcurrentHashMap.newKeySet();
    private final Set<UUID> visibleOnlineUsers = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Boolean> visibilityPrefs = new ConcurrentHashMap<>();
    private final Map<UUID, Instant> lastSeen = new ConcurrentHashMap<>();

    private static final long TIMEOUT_SECONDS = 30;

    public List<String> getVisibleOnlineUsers() {
        return visibleOnlineUsers.stream().map(UUID::toString).toList();
    }

    public void userConnected(UUID userId) {
        // Mark as connected; visibility is handled separately via setVisibilityPreference().
        updateHeartbeat(userId);
    }

    public void userDisconnected(UUID userId) {
        boolean changed = false;
        if (connectedUsers.remove(userId)) {
            changed = true;
        }
        lastSeen.remove(userId);

        // If they were visible online, remove and broadcast.
        if (visibleOnlineUsers.remove(userId)) {
            changed = true;
        }

        if (changed) {
            broadcast();
        }
    }

    public void updateHeartbeat(UUID userId) {
        lastSeen.put(userId, Instant.now());

        boolean changed = false;
        boolean wasDisconnected = !connectedUsers.contains(userId);
        if (wasDisconnected) {
            connectedUsers.add(userId);
            changed = true;
            log.info("User {} connected via heartbeat", userId);
        }

        // Sync visibility: only visible if preference is true.
        if (Boolean.TRUE.equals(visibilityPrefs.getOrDefault(userId, true))) {
            if (visibleOnlineUsers.add(userId)) {
                changed = true;
            }
        } else {
            if (visibleOnlineUsers.remove(userId)) {
                changed = true;
            }
        }

        if (changed) {
            broadcast();
        }
    }

    /**
     * Update a user's visibility preference (show_online).
     * This should be called after DB is updated (toggle API), and also on WS connect (to seed cache).
     *
     * Note: visibility does NOT imply connected; if user isn't connected, they won't be visible online.
     */
    public void setVisibilityPreference(UUID userId, boolean showOnline) {
        visibilityPrefs.put(userId, showOnline);

        boolean changed = false;
        if (showOnline && connectedUsers.contains(userId)) {
            changed = visibleOnlineUsers.add(userId) || changed;
        } else {
            changed = visibleOnlineUsers.remove(userId) || changed;
        }

        // Always broadcast on explicit preference change to keep FE in sync.
        log.info("User {} visibility preference changed to {}, broadcasting...", userId, showOnline ? "ONLINE" : "OFFLINE");
        broadcast();
    }

    @Scheduled(fixedRate = 10000)
    public void cleanupStaleConnections() {
        Instant now = Instant.now();
        Set<UUID> staleUsers = new java.util.HashSet<>();
        
        lastSeen.forEach((userId, lastSeenTime) -> {
            long secondsSinceLastSeen = now.getEpochSecond() - lastSeenTime.getEpochSecond();
            if (secondsSinceLastSeen > TIMEOUT_SECONDS) {
                staleUsers.add(userId);
            }
        });
        
        if (!staleUsers.isEmpty()) {
            staleUsers.forEach(userId -> {
                log.debug("User {} timed out (no heartbeat for {}s)", userId, TIMEOUT_SECONDS);
                connectedUsers.remove(userId);
                visibleOnlineUsers.remove(userId);
                lastSeen.remove(userId);
            });
            broadcast();
        }
    }

    private void broadcast() {
        var userList = getVisibleOnlineUsers();
        messagingTemplate.convertAndSend("/topic/online-users", userList);
        log.info("Broadcasted {} visible-online users to /topic/online-users: {}", visibleOnlineUsers.size(), userList);
    }
}



