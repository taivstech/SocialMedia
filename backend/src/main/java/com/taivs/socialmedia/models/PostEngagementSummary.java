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
@Table(name = "post_engagement_summary", indexes = {
    @Index(name = "idx_post_engagement_summary_score", columnList = "engagement_score DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostEngagementSummary {
    
    @Id
    @Column(name = "post_id")
    private UUID postId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", insertable = false, updatable = false)
    private Post post;
    
    @Column(name = "like_count")
    @Builder.Default
    private Integer likeCount = 0;
    
    @Column(name = "comment_count")
    @Builder.Default
    private Integer commentCount = 0;
    
    @Column(name = "share_count")
    @Builder.Default
    private Integer shareCount = 0;
    
    @Column(name = "report_count")
    @Builder.Default
    private Integer reportCount = 0;
    
    @Column(name = "view_count")
    @Builder.Default
    private Integer viewCount = 0;
    
    @Column(name = "engagement_score", precision = 10, scale = 4)
    private BigDecimal engagementScore;
    
    @UpdateTimestamp
    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;
}
