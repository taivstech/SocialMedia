package com.taivs.socialmedia.dtos.response;

import com.taivs.socialmedia.enums.VisibilityPost;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class StoryResponse {
    private UUID id;
    private UUID userId;
    private String username;
    private String userAvatar;
    private String fileUrl;
    private String contentType;
    private Instant createdAt;
    private Instant expiresAt;
    private VisibilityPost visibility;
    private boolean isOwner;
}
