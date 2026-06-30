package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.UserEngagementSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserEngagementSummaryRepository extends JpaRepository<UserEngagementSummary, UUID> {
    
    Optional<UserEngagementSummary> findByUserId(UUID userId);
}
