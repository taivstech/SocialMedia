package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.PostRecommendationScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PostRecommendationScoreRepository extends JpaRepository<PostRecommendationScore, UUID> {
    
    Optional<PostRecommendationScore> findByPostId(UUID postId);
    
    @Query("SELECT p FROM PostRecommendationScore p ORDER BY p.finalScore DESC")
    List<PostRecommendationScore> findTopScores(Pageable pageable);
    
    @Query(value = "SELECT * FROM post_recommendation_score ORDER BY final_score DESC LIMIT :limit",
           nativeQuery = true)
    List<PostRecommendationScore> findTopPostsByScore(@Param("limit") int limit);
    
    @Query(value = "SELECT * FROM post_recommendation_score WHERE post_id IN :postIds ORDER BY final_score DESC",
           nativeQuery = true)
    List<PostRecommendationScore> findScoresByPostIds(@Param("postIds") List<UUID> postIds);
}
