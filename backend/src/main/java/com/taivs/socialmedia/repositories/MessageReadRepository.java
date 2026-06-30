package com.taivs.socialmedia.repositories;

import com.taivs.socialmedia.models.MessageRead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface MessageReadRepository extends JpaRepository<MessageRead, UUID> {
    
    /**
     * Check if a user has read a specific message
     */
    @Query("SELECT mr FROM MessageRead mr WHERE mr.message.id = :messageId AND mr.user.id = :userId")
    Optional<MessageRead> findByMessageIdAndUserId(@Param("messageId") UUID messageId, @Param("userId") UUID userId);
    
    /**
     * Count unread messages for a user in a conversation
     * (messages not in message_read for this user, excluding their own messages)
     */
    @Query("SELECT COUNT(m) FROM Message m " +
           "WHERE m.conversation.id = :conversationId " +
           "AND m.sender.id != :userId " +
           "AND m.isDeleted = false " +
           "AND NOT EXISTS (" +
           "  SELECT mr FROM MessageRead mr " +
           "  WHERE mr.message.id = m.id AND mr.user.id = :userId" +
           ")")
    long countUnreadMessagesByConversationAndUser(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);

    /**
     * Bulk insert message_read rows for all unread messages in a conversation.
     * Single native query replaces N+1 loop (load all messages → check each → insert each).
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO message_read (id, message_id, user_id, read_at)
            SELECT gen_random_uuid(), m.id, :userId, NOW()
            FROM message m
            WHERE m.conversation_id = :conversationId
              AND m.sender_id != :userId
              AND m.is_deleted = false
              AND NOT EXISTS (
                  SELECT 1 FROM message_read mr
                  WHERE mr.message_id = m.id AND mr.user_id = :userId
              )
            """)
    int bulkMarkAsRead(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);
}

