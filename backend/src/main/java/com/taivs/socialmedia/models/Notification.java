package com.taivs.socialmedia.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification")
@Getter
@Setter
public class Notification {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    private User user;

    private String type;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String message;

    private String referenceType;
    private UUID referenceId;

    @ManyToOne(fetch = FetchType.LAZY)
    private User actor;

    @Column(name = "is_read")
    private Boolean isRead;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "created_at")
    private Instant createdAt;
}

