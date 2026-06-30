package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.PostEngagementSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PostEngagementSummaryRepository extends JpaRepository<PostEngagementSummary, UUID> {
    
    Optional<PostEngagementSummary> findByPostId(UUID postId);
}
