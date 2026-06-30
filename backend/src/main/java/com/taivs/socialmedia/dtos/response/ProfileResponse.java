package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileResponse {
    private UUID id;
    private String username;
    private String email;
    @JsonProperty("full_name")
    private String fullName;
    private LocalDate dob;
    private String bio;
    @JsonProperty("profile_picture")
    private String profilePicture;
    @JsonProperty("cover_photo")
    private String coverPhoto;
    private String location;

    @JsonProperty("show_online")
    private Boolean showOnline;

    /**
     * Profile privacy (Instagram-like).
     * - false: PUBLIC
     * - true: PRIVATE
     */
    @JsonProperty("is_private")
    private Boolean isPrivate;

    @JsonProperty("followers_count")
    private Long followersCount;

    @JsonProperty("following_count")
    private Long followingCount;

    @JsonProperty("posts_count")
    private Long postsCount;

    /**
     * Relationship (viewer -> this profile)
     */
    @JsonProperty("is_following")
    private Boolean isFollowing;

    @JsonProperty("is_requested")
    private Boolean isRequested;

    /**
     * Relationship (this profile -> viewer)
     */
    @JsonProperty("is_followed_by")
    private Boolean isFollowedBy;

    /**
     * Derived permission: can the current viewer see posts/media?
     */
    @JsonProperty("can_view_content")
    private Boolean canViewContent;
}

