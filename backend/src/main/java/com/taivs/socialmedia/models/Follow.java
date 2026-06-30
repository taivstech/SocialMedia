package com.taivs.socialmedia.models;

import com.taivs.socialmedia.enums.FollowStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "follow",
        uniqueConstraints = @UniqueConstraint(columnNames = {"follower_id", "followed_user_id"})
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Follow {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "follower_id")
    private User follower;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "followed_user_id")
    private User followedUser;

    @Enumerated(EnumType.STRING)
    private FollowStatus status;

    @Column(name = "requested_at")
    private Instant requestedAt;
    
    @Column(name = "responded_at")
    private Instant respondedAt;
}


