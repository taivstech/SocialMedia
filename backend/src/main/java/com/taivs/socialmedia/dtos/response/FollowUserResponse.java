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
public class FollowUserResponse {

    @JsonProperty("user_id")
    private UUID userId;

    private String username;

    private String avatar;

    private String name;

    @JsonProperty("followed_at")
    private Instant followedAt;
}

