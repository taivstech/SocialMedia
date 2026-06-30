package com.taivs.socialmedia.services;

import java.util.List;
import java.util.UUID;

/**
 * Client interface for the Python content-based recommendation service.
 */
public interface ContentRecommendationClient {

    /**
     * Get personalized post recommendations from the ML service.
     *
     * @param userId user ID
     * @param limit  max results
     * @return ordered list of recommended post IDs (highest score first)
     */
    List<UUID> getRecommendations(UUID userId, int limit);

    /**
     * Get posts similar to a given post.
     *
     * @param postId post ID
     * @param limit  max results
     * @return ordered list of similar post IDs
     */
    List<UUID> getSimilarPosts(UUID postId, int limit);

    /**
     * @return true if the Python service is reachable
     */
    boolean isAvailable();
}
