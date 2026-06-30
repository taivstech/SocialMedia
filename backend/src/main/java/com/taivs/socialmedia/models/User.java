package com.taivs.socialmedia.models;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "\"user\"")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User extends BaseEntity {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(unique = true)
    private String email;

    @Column(name = "full_name", length = 100)
    private String fullName;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "profile_picture")
    private String profilePicture;

    @Column(name = "profile_picture_file_id")
    private String profilePictureFileId;

    @Column(name = "cover_photo")
    private String coverPhoto;

    @Column(name = "cover_photo_file_id")
    private String coverPhotoFileId;

    @Column(name = "location")
    private String location;

    private LocalDate dob;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "show_online")
    @Builder.Default
    private Boolean showOnline = true;

    /**
     * Profile privacy (Instagram-like).
     * - false (default): PUBLIC, anyone can view posts
     * - true: PRIVATE, only ACCEPTED followers can view posts
     */
    @Column(name = "is_private")
    @Builder.Default
    private Boolean isPrivate = false;

    @Column(name = "followers_count")
    private Integer followersCount;

    @Column(name = "following_count")
    private Integer following_Count;

    @Column(name = "connections")
    private Integer connections;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_role", joinColumns = @JoinColumn(name = "user_id"), inverseJoinColumns = @JoinColumn(name = "role_name"))
    private Set<Role> roles;
}
