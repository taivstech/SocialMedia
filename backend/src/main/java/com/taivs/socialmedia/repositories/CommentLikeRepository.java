package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CommentLikeRepository extends JpaRepository<CommentLike, UUID> {
    boolean existsByCommentIdAndUserId(UUID commentId, UUID userId);
    Optional<CommentLike> findByCommentIdAndUserId(UUID commentId, UUID userId);
    long countByCommentId(UUID commentId);
}

