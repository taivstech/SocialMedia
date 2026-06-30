package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.VisibilityPost;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface PostRepository extends JpaRepository<Post, UUID> {
    

    Page<Post> findByAuthorOrderByCreatedAtDesc(User author, Pageable pageable);
    

    Page<Post> findByAuthorIdOrderByCreatedAtDesc(UUID authorId, Pageable pageable);
    
    Page<Post> findByAuthorIdInOrderByCreatedAtDesc(List<UUID> userIds, Pageable pageable);

    @Query("""
            SELECT p FROM Post p
            WHERE p.author.id = :authorId
              AND (
                  p.author.id = :viewerId
                  OR p.visibility = 'PUBLIC'
                  OR (p.visibility = 'FRIEND' AND EXISTS (
                      SELECT f1 FROM Follow f1
                      WHERE f1.follower.id = :viewerId
                        AND f1.followedUser.id = :authorId
                        AND f1.status = 'ACCEPTED'
                  ) AND EXISTS (
                      SELECT f2 FROM Follow f2
                      WHERE f2.follower.id = :authorId
                        AND f2.followedUser.id = :viewerId
                        AND f2.status = 'ACCEPTED'
                  ))
              )
            ORDER BY p.createdAt DESC
            """)
    Page<Post> findVisiblePostsByAuthorId(
            @Param("authorId") UUID authorId,
            @Param("viewerId") UUID viewerId,
            Pageable pageable);

    @Query("""
            SELECT p FROM Post p
            WHERE p.author.id = :viewerId
               OR (p.author.id IN :followedUserIds AND (
                    p.visibility = 'PUBLIC'
                    OR (p.visibility = 'FRIEND' AND EXISTS (
                        SELECT f FROM Follow f
                        WHERE f.follower.id = p.author.id
                          AND f.followedUser.id = :viewerId
                          AND f.status = 'ACCEPTED'
                    ))
               ))
            ORDER BY p.createdAt DESC
            """)
    Page<Post> findVisiblePostsFromFollowedAndSelf(
            @Param("viewerId") UUID viewerId,
            @Param("followedUserIds") List<UUID> followedUserIds,
            Pageable pageable);

    /**
     * Trending public posts for the out-of-network recommendation feed.
     * Excludes posts from a given list of author IDs (followed users + self)
     * so the caller does not need to filter in Java.
     * Falls back to "all public posts" when excludedAuthorIds is empty.
     */
    @Query("""
            SELECT p FROM Post p
            WHERE p.visibility = :visibility
              AND (:#{#excludedAuthorIds.size()} = 0 OR p.author.id NOT IN :excludedAuthorIds)
            ORDER BY p.createdAt DESC
            """)
    Page<Post> findPublicPostsExcludingAuthors(
            @Param("visibility") VisibilityPost visibility,
            @Param("excludedAuthorIds") List<UUID> excludedAuthorIds,
            Pageable pageable);

    long countByAuthorId(UUID authorId);

    @Modifying
    @Query("UPDATE Post p SET p.likesCount = p.likesCount + 1 WHERE p.id = :postId")
    void incrementLikesCount(@Param("postId") UUID postId);

    @Modifying
    @Query("UPDATE Post p SET p.likesCount = CASE WHEN p.likesCount > 0 THEN p.likesCount - 1 ELSE 0 END WHERE p.id = :postId")
    void decrementLikesCount(@Param("postId") UUID postId);

    @Modifying
    @Query("UPDATE Post p SET p.commentsCount = p.commentsCount + 1 WHERE p.id = :postId")
    void incrementCommentsCount(@Param("postId") UUID postId);

    @Modifying
    @Query("UPDATE Post p SET p.commentsCount = CASE WHEN p.commentsCount > 0 THEN p.commentsCount - 1 ELSE 0 END WHERE p.id = :postId")
    void decrementCommentsCount(@Param("postId") UUID postId);
}

