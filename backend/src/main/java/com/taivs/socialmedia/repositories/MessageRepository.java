package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MessageRepository extends JpaRepository<Message, UUID> {
    
    /**
     * Find all messages in a conversation (newest first)
     */
    @Query("SELECT m FROM Message m " +
           "WHERE m.conversation.id = :conversationId " +
           "AND m.isDeleted = false " +
           "ORDER BY m.createdAt DESC")
    List<Message> findByConversationIdOrderByCreatedAtDesc(@Param("conversationId") UUID conversationId);
    
    /**
     * Count unread messages for a user in a conversation
     * @deprecated Use MessageReadRepository.countUnreadMessagesByConversationAndUser instead
     */
    @Deprecated
    @Query("SELECT COUNT(m) FROM Message m " +
           "LEFT JOIN ConversationParticipant cp ON cp.conversation.id = m.conversation.id AND cp.user.id = :userId " +
           "WHERE m.conversation.id = :conversationId " +
           "AND m.sender.id != :userId " +
           "AND m.createdAt > COALESCE(cp.lastSeenAt, m.conversation.createdAt)")
    long countUnreadMessages(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);
}

