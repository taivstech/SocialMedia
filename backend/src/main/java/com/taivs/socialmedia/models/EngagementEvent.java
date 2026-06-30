package com.taivs.socialmedia.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "engagement_event", indexes = {
    @Index(name = "idx_engagement_user_created", columnList = "user_id, created_at DESC"),
    @Index(name = "idx_engagement_post_created", columnList = "post_id, created_at DESC"),
    @Index(name = "idx_engagement_type", columnList = "event_type"),
    @Index(name = "idx_engagement_user_post", columnList = "user_id, post_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EngagementEvent {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;
    
    @Column(name = "event_type", nullable = false, length = 20)
    private String eventType; // like, comment, share, report, block
    
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
