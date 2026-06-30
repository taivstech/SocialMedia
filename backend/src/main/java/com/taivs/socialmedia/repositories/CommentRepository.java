package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface CommentRepository extends JpaRepository<Comment, UUID> {
    
    /**
     * Find top-level comments for a post (no parent)
     */
    @Query("SELECT c FROM Comment c WHERE c.post.id = :postId AND c.parent IS NULL ORDER BY c.createdAt DESC")
    Page<Comment> findByPostIdAndParentIsNullOrderByCreatedAtDesc(@Param("postId") UUID postId, Pageable pageable);
    
    /**
     * Find replies to a comment
     */
    @Query("SELECT c FROM Comment c WHERE c.parent.id = :parentId ORDER BY c.createdAt ASC")
    Page<Comment> findByParentIdOrderByCreatedAtAsc(@Param("parentId") UUID parentId, Pageable pageable);
    
    /**
     * Count comments for a post (top-level only)
     */
    @Query("SELECT COUNT(c) FROM Comment c WHERE c.post.id = :postId AND c.parent IS NULL")
    long countByPostIdAndParentIsNull(@Param("postId") UUID postId);

    @Modifying
    @Query("UPDATE Comment c SET c.replyCount = c.replyCount + 1 WHERE c.id = :commentId")
    void incrementReplyCount(@Param("commentId") UUID commentId);

    @Modifying
    @Query("UPDATE Comment c SET c.replyCount = CASE WHEN c.replyCount > 0 THEN c.replyCount - 1 ELSE 0 END WHERE c.id = :commentId")
    void decrementReplyCount(@Param("commentId") UUID commentId);

    @Modifying
    @Query("UPDATE Comment c SET c.likesCount = c.likesCount + 1 WHERE c.id = :commentId")
    void incrementLikesCount(@Param("commentId") UUID commentId);

    @Modifying
    @Query("UPDATE Comment c SET c.likesCount = CASE WHEN c.likesCount > 0 THEN c.likesCount - 1 ELSE 0 END WHERE c.id = :commentId")
    void decrementLikesCount(@Param("commentId") UUID commentId);
}

