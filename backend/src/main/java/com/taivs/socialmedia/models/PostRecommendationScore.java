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
@Table(name = "post_recommendation_score", indexes = {
    @Index(name = "idx_post_score_final", columnList = "final_score DESC"),
    @Index(name = "idx_post_score_updated", columnList = "updated_at DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PostRecommendationScore {
    
    @Id
    @Column(name = "post_id")
    private UUID postId;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", insertable = false, updatable = false)
    private Post post;
    
    @Column(name = "popularity_score", precision = 10, scale = 4)
    private BigDecimal popularityScore;
    
    @Column(name = "quality_score", precision = 10, scale = 4)
    private BigDecimal qualityScore;
    
    @Column(name = "engagement_score", precision = 10, scale = 4)
    private BigDecimal engagementScore;
    
    @Column(name = "final_score", precision = 10, scale = 4)
    private BigDecimal finalScore;
    
    @Column(name = "like_count")
    @Builder.Default
    private Integer likeCount = 0;
    
    @Column(name = "comment_count")
    @Builder.Default
    private Integer commentCount = 0;
    
    @Column(name = "share_count")
    @Builder.Default
    private Integer shareCount = 0;
    
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
