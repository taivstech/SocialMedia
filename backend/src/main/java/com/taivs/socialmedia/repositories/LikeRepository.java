package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public interface LikeRepository extends JpaRepository<Like, UUID> {
    
    /**
     * Check if a user liked a post
     */
    @Query("SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END FROM Like l WHERE l.post.id = :postId AND l.user.id = :userId")
    boolean existsByPostIdAndUserId(@Param("postId") UUID postId, @Param("userId") UUID userId);
    
    /**
     * Batch check: return post IDs that a user has liked, from a given list of post IDs.
     * Eliminates N+1 when mapping a page of posts.
     */
    @Query("SELECT l.post.id FROM Like l WHERE l.user.id = :userId AND l.post.id IN :postIds")
    Set<UUID> findLikedPostIdsByUserIdAndPostIds(@Param("userId") UUID userId, @Param("postIds") List<UUID> postIds);
    
    /**
     * Find like by post and user
     */
    @Query("SELECT l FROM Like l WHERE l.post.id = :postId AND l.user.id = :userId")
    Optional<Like> findByPostIdAndUserId(@Param("postId") UUID postId, @Param("userId") UUID userId);
    
    /**
     * Count likes for a post
     */
    @Query("SELECT COUNT(l) FROM Like l WHERE l.post.id = :postId")
    long countByPostId(@Param("postId") UUID postId);
}

