package com.taivs.socialmedia.services;

import com.taivs.socialmedia.models.Post;

import java.util.List;
import java.util.UUID;

public interface RecommendationService {
    List<Post> getRecommendedFeed(UUID userId, int pageSize);

    void updateAllRecommendationScores();
}