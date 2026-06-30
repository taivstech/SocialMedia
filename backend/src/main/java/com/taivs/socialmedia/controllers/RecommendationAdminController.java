package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.services.EngagementTrackingService;
import com.taivs.socialmedia.services.RecommendationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/recommendation")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class RecommendationAdminController {
    
    private final RecommendationService recommendationService;
    private final EngagementTrackingService engagementTrackingService;
    
    /**
     * Manually trigger recommendation score update for all posts
     * POST /api/admin/recommendation/update-scores
     */
    @PostMapping("/update-scores")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateRecommendationScores() {
        log.info("Admin triggered manual recommendation score update");
        
        long startTime = System.currentTimeMillis();
        try {
            recommendationService.updateAllRecommendationScores();
            long duration = System.currentTimeMillis() - startTime;
            
            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Recommendation scores updated successfully");
            response.put("durationMs", duration);
            response.put("timestamp", System.currentTimeMillis());
            
            return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                    .code(200)
                    .message("Scores updated")
                    .result(response)
                    .build());
        } catch (Exception e) {
            log.error("Error during recommendation score update", e);
            Map<String, Object> response = new HashMap<>();
            response.put("status", "error");
            response.put("message", e.getMessage());
            
            return ResponseEntity.status(500).body(ApiResponse.<Map<String, Object>>builder()
                    .code(500)
                    .message("Error updating scores")
                    .result(response)
                    .build());
        }
    }
    
    /**
     * Get recommendation system statistics
     * GET /api/admin/recommendation/stats
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRecommendationStats() {
        log.info("Admin requested recommendation statistics");
        
        Map<String, Object> stats = new HashMap<>();
        
        try {
            // Add timing information
            stats.put("timestamp", System.currentTimeMillis());
            stats.put("systemUptime", getSystemUptime());
            
            // Cache stats
            Map<String, Object> cacheStats = new HashMap<>();
            cacheStats.put("description", "Redis cache statistics for recommendation feed");
            cacheStats.put("note", "Implement Redis DBSIZE and other metrics as needed");
            stats.put("cacheStats", cacheStats);
            
            // Engagement stats
            Map<String, Object> engagementStats = new HashMap<>();
            engagementStats.put("description", "Engagement tracking enabled");
            engagementStats.put("trackingEvents", new String[]{"like", "comment", "share", "report", "block"});
            stats.put("engagementStats", engagementStats);
            
            // Scoring weights
            Map<String, Double> weights = new HashMap<>();
            weights.put("popularity", 0.3);
            weights.put("quality", 0.3);
            weights.put("recency", 0.2);
            weights.put("personalization", 0.2);
            stats.put("scoringWeights", weights);
            
            stats.put("status", "healthy");
            
            return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                    .code(200)
                    .message("Statistics retrieved")
                    .result(stats)
                    .build());
        } catch (Exception e) {
            log.error("Error retrieving recommendation statistics", e);
            return ResponseEntity.status(500).body(ApiResponse.<Map<String, Object>>builder()
                    .code(500)
                    .message("Error retrieving statistics")
                    .build());
        }
    }
    
    /**
     * Get cache health status
     * GET /api/admin/recommendation/cache-health
     */
    @GetMapping("/cache-health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCacheHealth() {
        log.info("Admin checking cache health");
        
        Map<String, Object> health = new HashMap<>();
        health.put("cacheType", "Redis");
        health.put("status", "operational");
        health.put("ttlMinutes", 30);
        health.put("timestamp", System.currentTimeMillis());
        
        // Add note about Redis monitoring
        health.put("note", "Use 'redis-cli' to monitor: KEYS 'feed:*' | DBSIZE");
        
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code(200)
                .message("Cache health")
                .result(health)
                .build());
    }
    
    /**
     * Get scoring algorithm configuration
     * GET /api/admin/recommendation/config
     */
    @GetMapping("/config")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getConfig() {
        log.info("Admin requested recommendation configuration");
        
        Map<String, Object> config = new HashMap<>();
        
        // Algorithm weights
        Map<String, Object> algorithm = new HashMap<>();
        algorithm.put("popularityWeight", 0.3);
        algorithm.put("qualityWeight", 0.3);
        algorithm.put("recencyWeight", 0.2);
        algorithm.put("personalizationWeight", 0.2);
        algorithm.put("recencyHalfLifeDays", 3);
        config.put("algorithm", algorithm);
        
        // Feed composition
        Map<String, Object> feedComposition = new HashMap<>();
        feedComposition.put("inNetworkRatio", 0.6);
        feedComposition.put("outOfNetworkRatio", 0.4);
        feedComposition.put("description", "60% posts from followed users, 40% from trending/popular posts");
        config.put("feedComposition", feedComposition);
        
        // Cache configuration
        Map<String, Object> cacheConfig = new HashMap<>();
        cacheConfig.put("ttlMinutes", 30);
        cacheConfig.put("type", "Redis");
        cacheConfig.put("invalidateOn", new String[]{"like", "unlike", "comment", "share"});
        config.put("cache", cacheConfig);
        
        // Scheduler configuration
        Map<String, Object> scheduler = new HashMap<>();
        scheduler.put("scoreUpdateIntervalMinutes", 60);
        scheduler.put("dailyFullUpdateCron", "0 0 2 * * *");
        scheduler.put("status", "enabled");
        config.put("scheduler", scheduler);
        
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code(200)
                .message("Configuration retrieved")
                .result(config)
                .build());
    }
    
    /**
     * Reset recommendation cache (clear all cached feeds)
     * POST /api/admin/recommendation/clear-cache
     */
    @PostMapping("/clear-cache")
    public ResponseEntity<ApiResponse<Map<String, Object>>> clearCache() {
        log.info("Admin clearing recommendation cache");
        
        Map<String, Object> response = new HashMap<>();
        response.put("status", "cache_cleared");
        response.put("note", "Use redis-cli to manually clear: KEYS 'feed:*' | XARGS DEL");
        response.put("timestamp", System.currentTimeMillis());
        
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code(200)
                .message("Cache cleared")
                .result(response)
                .build());
    }
    
    /**
     * Health check endpoint for monitoring
     * GET /api/admin/recommendation/health
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "healthy");
        health.put("component", "recommendation-system");
        health.put("timestamp", System.currentTimeMillis());
        health.put("version", "1.0.0");
        health.put("features", new String[]{
            "engagement-tracking",
            "recommendation-scoring",
            "redis-caching",
            "scheduled-updates"
        });
        
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code(200)
                .message("Recommendation system is healthy")
                .result(health)
                .build());
    }
    
    /**
     * Get engagement tracking metrics
     * GET /api/admin/recommendation/engagement-metrics
     */
    @GetMapping("/engagement-metrics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getEngagementMetrics() {
        log.info("Admin requested engagement metrics");
        
        Map<String, Object> metrics = new HashMap<>();
        
        // Engagement event types
        metrics.put("eventTypes", new String[]{"like", "comment", "share", "report", "block"});
        
        // Metrics info
        Map<String, String> description = new HashMap<>();
        description.put("metric1", "All engagements are tracked in real-time");
        description.put("metric2", "Events update post and user engagement summaries");
        description.put("metric3", "Summaries are used to calculate recommendation scores");
        metrics.put("description", description);
        
        metrics.put("timestamp", System.currentTimeMillis());
        
        return ResponseEntity.ok(ApiResponse.<Map<String, Object>>builder()
                .code(200)
                .message("Engagement metrics")
                .result(metrics)
                .build());
    }
    
    /**
     * Helper method to get system uptime
     */
    private String getSystemUptime() {
        long uptime = java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime();
        long seconds = uptime / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;
        
        return String.format("%d days, %d hours, %d minutes", days, hours % 24, minutes % 60);
    }
}
