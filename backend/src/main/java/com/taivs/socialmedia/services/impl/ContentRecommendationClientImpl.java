package com.taivs.socialmedia.services.impl;

import com.taivs.socialmedia.services.ContentRecommendationClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

/**
 * REST client that calls the Python recommendation microservice.
 * Gracefully degrades: if Python service is down, returns empty list
 * and the caller falls back to the existing Java rule-based scoring.
 */
@Service
@Slf4j
public class ContentRecommendationClientImpl implements ContentRecommendationClient {

    private final RestClient restClient;

    public ContentRecommendationClientImpl(
            @Value("${recommendation.python-service-url:http://localhost:8000}") String baseUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public List<UUID> getRecommendations(UUID userId, int limit) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get()
                    .uri("/recommend/{userId}?limit={limit}", userId, limit)
                    .retrieve()
                    .body(Map.class);

            return extractPostIds(response, "recommendations");
        } catch (Exception e) {
            log.warn("Python recommendation service unavailable: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public List<UUID> getSimilarPosts(UUID postId, int limit) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get()
                    .uri("/similar/{postId}?limit={limit}", postId, limit)
                    .retrieve()
                    .body(Map.class);

            return extractPostIds(response, "similar_posts");
        } catch (Exception e) {
            log.warn("Python recommendation service unavailable for similar posts: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public boolean isAvailable() {
        try {
            restClient.get().uri("/health").retrieve().body(Map.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private List<UUID> extractPostIds(Map<String, Object> response, String key) {
        if (response == null || !response.containsKey(key)) {
            return Collections.emptyList();
        }

        List<Map<String, Object>> items = (List<Map<String, Object>>) response.get(key);
        List<UUID> ids = new ArrayList<>(items.size());
        for (Map<String, Object> item : items) {
            Object postId = item.get("post_id");
            if (postId != null) {
                ids.add(UUID.fromString(postId.toString()));
            }
        }
        return ids;
    }
}
