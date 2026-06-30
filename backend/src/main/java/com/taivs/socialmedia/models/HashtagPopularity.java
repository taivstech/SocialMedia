package com.taivs.socialmedia.models;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "hashtag_popularity", indexes = {
    @Index(name = "idx_hashtag_popularity_score", columnList = "engagement_score DESC"),
    @Index(name = "idx_hashtag_popularity_updated", columnList = "last_updated DESC")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HashtagPopularity {

    @Id
    @Column(name = "hashtag", length = 100)
    private String hashtag;

    @Column(name = "usage_count")
    @Builder.Default
    private Integer usageCount = 0;

    @Column(name = "engagement_score", precision = 10, scale = 4)
    @Builder.Default
    private BigDecimal engagementScore = BigDecimal.ZERO;

    @UpdateTimestamp
    @Column(name = "last_updated", nullable = false)
    private Instant lastUpdated;
}
