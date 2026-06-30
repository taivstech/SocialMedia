package com.taivs.socialmedia.models;

import com.taivs.socialmedia.enums.AuthProviderType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "user_identity",
        uniqueConstraints = @UniqueConstraint(columnNames = {"provider", "provider_user_id"})
)
@Getter
@Setter
public class UserIdentity {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    private AuthProviderType provider;

    @Column(name = "provider_user_id")
    private String providerUserId;
    
    @Column(name = "provider_email")
    private String providerEmail;

    @Column(name = "linked_at")
    private Instant linkedAt;
}
