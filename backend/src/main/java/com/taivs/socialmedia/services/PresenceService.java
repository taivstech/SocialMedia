package com.taivs.socialmedia.services;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;

public interface PresenceService {
    public List<String> getVisibleOnlineUsers();
    public void userConnected(UUID userId);
    public void userDisconnected(UUID userId);
    public void updateHeartbeat(UUID userId);
    public void setVisibilityPreference(UUID userId, boolean showOnline);
    public void cleanupStaleConnections();
}
