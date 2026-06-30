package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentResponse {
    private UUID id;
    private UUID postId;

    @JsonProperty("parent_comment_id")
    private UUID parentCommentId;

    @JsonProperty("user_id")
    private UUID userId;
    private String username;
    @JsonProperty("user_avatar")
    private String userAvatar;
    @JsonProperty("user_name")
    private String userName; // firstName + lastName
    
    private String content;

    @JsonProperty("reply_count")
    private Integer replyCount;

    @JsonProperty("likes_count")
    private Integer likesCount;

    @JsonProperty("is_edited")
    private Boolean isEdited;

    @JsonProperty("created_at")
    private Instant createdAt;

    @JsonProperty("update_at")
    private Instant updatedAt;
    @JsonProperty("time_ago")
    private String timeAgo;  // Formatted time using Strategy Pattern
    
    // Extra info for current user
    @JsonProperty("is_owner")
    private Boolean isOwner;

    @JsonProperty("is_liked")
    private Boolean isLiked;
}

