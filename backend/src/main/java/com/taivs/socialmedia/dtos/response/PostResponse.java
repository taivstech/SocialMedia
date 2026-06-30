package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.PostType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostResponse {
    private UUID id;
    
    // Author info
    @JsonProperty("author_id")
    private UUID authorId;
    @JsonProperty("author_username")
    private String authorUsername;
    @JsonProperty("author_avatar")
    private String authorAvatar;
    @JsonProperty("author_name")
    private String authorName;

    // Post content (đồng bộ theo Post entity hiện tại)
    private String content;

    @JsonProperty("image_urls")
    private List<String> imageUrls;

    @JsonProperty("video_urls")
    private List<String> videoUrls;

    @JsonProperty("post_type")
    private PostType postType;

    // Engagement metrics
    @JsonProperty("likes_count")
    private Integer likesCount;
    @JsonProperty("comments_count")
    private Integer commentsCount;

    private String visibility;
    
    // Timestamps
    @JsonProperty("created_at")
    private Instant createdAt;
    @JsonProperty("updated_at")
    private Instant updatedAt;
    @JsonProperty("time_ago")
    private String timeAgo;  // Formatted time using Strategy Pattern
    
    // User-specific info
    @JsonProperty("is_liked")
    private Boolean isLiked;
    @JsonProperty("is_owner")
    private Boolean isOwner;
}

