package com.taivs.socialmedia.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_engagement_summary", indexes = {
    @Index(name = "idx_engagement_summary_updated", columnList = "last_updated DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEngagementSummary {
    
    @Id
    @Column(name = "user_id")
    private UUID userId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;
    
    @Column(name = "total_likes_made")
    @Builder.Default
    private Integer totalLikesMade = 0;
    
    @Column(name = "total_comments")
    @Builder.Default
    private Integer totalComments = 0;
    
    @Column(name = "total_shares")
    @Builder.Default
    private Integer totalShares = 0;
    
    @Column(name = "total_posts_created")
    @Builder.Default
    private Integer totalPostsCreated = 0;
    
    @Column(name = "engagement_rate", precision = 10, scale = 4)
    private BigDecimal engagementRate;
    
    @UpdateTimestamp
    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;
}
