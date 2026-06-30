package com.taivs.socialmedia.models;

import com.taivs.socialmedia.enums.ConversationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "conversation")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type")
    private ConversationType type;

    private String name;
    
    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "participants_hash", length = 64)
    private String participantsHash;

    @Column(name = "last_message_text")
    private String lastMessageText;
    
    @Column(name = "last_message_at")
    private Instant lastMessageAt;
}

