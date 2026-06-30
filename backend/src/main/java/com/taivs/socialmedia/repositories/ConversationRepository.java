package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
    
    /**
     * Find all conversations where user is a participant
     */
    @Query("SELECT DISTINCT c FROM Conversation c " +
           "JOIN ConversationParticipant cp ON cp.conversation.id = c.id " +
           "WHERE cp.user.id = :userId " +
           "ORDER BY c.lastMessageAt DESC NULLS LAST, c.createdAt DESC")
    List<Conversation> findByParticipantUserId(@Param("userId") UUID userId);
    
    /**
     * Find direct conversation between two users
     */
    @Query("SELECT c FROM Conversation c " +
           "WHERE c.type = 'DIRECT' " +
           "AND c.participantsHash = :participantsHash")
    Optional<Conversation> findDirectConversationByHash(@Param("participantsHash") String participantsHash);
}

