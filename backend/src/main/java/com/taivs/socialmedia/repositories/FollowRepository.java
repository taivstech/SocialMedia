package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Follow;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.FollowStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FollowRepository extends JpaRepository<Follow, UUID> {

    Optional<Follow> findByFollowerIdAndFollowedUserId(UUID followerId, UUID followedUserId);

    boolean existsByFollowerIdAndFollowedUserIdAndStatus(UUID followerId, UUID followedUserId, FollowStatus status);

    long countByFollowerIdAndStatus(UUID followerId, FollowStatus status);

    long countByFollowedUserIdAndStatus(UUID followedUserId, FollowStatus status);

    @Query("SELECT f FROM Follow f WHERE f.follower.id = :followerId AND f.status = :status")
    List<Follow> findByFollowerIdAndStatus(@Param("followerId") UUID followerId, @Param("status") FollowStatus status);

    @Query("SELECT f FROM Follow f WHERE f.followedUser.id = :followedUserId AND f.status = :status")
    List<Follow> findByFollowedUserIdAndStatus(@Param("followedUserId") UUID followedUserId, @Param("status") FollowStatus status);

    @Query("SELECT f FROM Follow f WHERE f.follower.id = :followerId AND f.status = 'PENDING'")
    List<Follow> findSentRequests(@Param("followerId") UUID followerId);

    @Query("SELECT f FROM Follow f WHERE f.followedUser.id = :followedUserId AND f.status = 'PENDING'")
    List<Follow> findReceivedRequests(@Param("followedUserId") UUID followedUserId);

    @Query("SELECT f.followedUser.id FROM Follow f WHERE f.follower.id = :followerId AND f.status = :status")
    List<UUID> findFollowedUserIdsByFollowerIdAndStatus(@Param("followerId") UUID followerId, @Param("status") FollowStatus status);

    @Query("SELECT f.follower.id FROM Follow f WHERE f.followedUser.id = :followedUserId AND f.status = :status")
    List<UUID> findFollowerIdsByFollowedUserIdAndStatus(@Param("followedUserId") UUID followedUserId, @Param("status") FollowStatus status);

    boolean existsByFollowerAndFollowedUser(User follower, User followedUser);
}

