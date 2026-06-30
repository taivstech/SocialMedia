package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentRequest {
    
    @JsonProperty("post_id")
    @JsonAlias({"postId"})
    private UUID postId;

    @JsonProperty("parent_comment_id")
    private UUID parentCommentId; // null = top-level comment, non-null = reply
    
    @NotBlank(message = "Comment content cannot be empty")
    @Size(max = 1000, message = "Comment must not exceed 1000 characters")
    private String content;
}

