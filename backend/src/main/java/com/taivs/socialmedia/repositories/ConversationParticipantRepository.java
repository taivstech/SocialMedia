package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.ConversationParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationParticipantRepository extends JpaRepository<ConversationParticipant, UUID> {
    
    /**
     * Find all participants in a conversation
     */
    List<ConversationParticipant> findByConversationId(UUID conversationId);
    
    /**
     * Check if user is participant of conversation
     */
    @Query("SELECT CASE WHEN COUNT(cp) > 0 THEN true ELSE false END " +
           "FROM ConversationParticipant cp " +
           "WHERE cp.conversation.id = :conversationId AND cp.user.id = :userId")
    boolean isUserParticipant(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);
    
    /**
     * Find participant by conversation and user
     */
    Optional<ConversationParticipant> findByConversationIdAndUserId(UUID conversationId, UUID userId);
}

