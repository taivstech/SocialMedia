package com.taivs.socialmedia.models;

import com.taivs.socialmedia.models.keyId.UserRoleId;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_role")
@IdClass(UserRoleId.class)
@Getter
@Setter
public class UserRole {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Id
    @Column(name = "role_name")
    private String roleName;

    @Column(name = "assigned_at")
    private Instant assignedAt;
}
