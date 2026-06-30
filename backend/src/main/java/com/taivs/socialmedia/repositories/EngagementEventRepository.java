package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.EngagementEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EngagementEventRepository extends JpaRepository<EngagementEvent, UUID> {
    
    Page<EngagementEvent> findByUserId(UUID userId, Pageable pageable);
    
    Page<EngagementEvent> findByPostId(UUID postId, Pageable pageable);
    
    @Query("SELECT COUNT(e) FROM EngagementEvent e WHERE e.post.id = :postId AND e.eventType = :eventType")
    long countByPostIdAndEventType(@Param("postId") UUID postId, @Param("eventType") String eventType);
    
    @Query("SELECT e FROM EngagementEvent e WHERE e.user.id = :userId AND e.post.id = :postId AND e.eventType = :eventType")
    Optional<EngagementEvent> findByUserIdAndPostIdAndEventType(
        @Param("userId") UUID userId,
        @Param("postId") UUID postId,
        @Param("eventType") String eventType
    );
    
    @Query("SELECT COUNT(e) FROM EngagementEvent e WHERE e.user.id = :userId AND e.eventType = :eventType AND e.createdAt >= :since")
    long countUserEngagementSince(
        @Param("userId") UUID userId,
        @Param("eventType") String eventType,
        @Param("since") Instant since
    );
    
    @Query(value = "SELECT * FROM engagement_event WHERE user_id = :userId ORDER BY created_at DESC LIMIT :limit", 
           nativeQuery = true)
    List<EngagementEvent> findRecentUserEngagements(@Param("userId") UUID userId, @Param("limit") int limit);
    
    @Query(value = "SELECT * FROM engagement_event WHERE post_id = :postId ORDER BY created_at DESC LIMIT :limit",
           nativeQuery = true)
    List<EngagementEvent> findRecentPostEngagements(@Param("postId") UUID postId, @Param("limit") int limit);
}
