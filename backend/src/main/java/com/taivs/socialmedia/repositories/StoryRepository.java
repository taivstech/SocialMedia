package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Story;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface StoryRepository extends JpaRepository<Story, UUID> {

    // Find active stories for a user
    List<Story> findByUserIdAndExpiresAtAfter(UUID userId, Instant now);

    // Find active stories for list of users (e.g., friends)
    List<Story> findByUserIdInAndExpiresAtAfter(List<UUID> userIds, Instant now);

    // Find expired stories
    List<Story> findByExpiresAtBefore(Instant now);

    @Query("""
    SELECT s
    FROM Story s
    WHERE s.expiresAt > :now
      AND (
           s.user.id = :currentUserId
           OR s.user.id IN (
               SELECT f.followedUser.id
               FROM Follow f
               WHERE f.follower.id = :currentUserId
                 AND f.status = com.taivs.socialmedia.enums.FollowStatus.ACCEPTED
           )
      )
    ORDER BY s.user.id, s.createdAt DESC
""")
    List<Story> findActiveStoriesForFeed(
            UUID currentUserId,
            Instant now
    );
}
