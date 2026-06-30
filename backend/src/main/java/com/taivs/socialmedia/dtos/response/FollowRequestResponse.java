package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.taivs.socialmedia.enums.FollowStatus;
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
public class FollowRequestResponse {

    @JsonProperty("request_id")
    private UUID requestId;

    @JsonProperty("user_id")
    private UUID userId;

    private String username;

    private String avatar;

    private String name;

    private FollowStatus status;

    @JsonProperty("requested_at")
    private Instant requestedAt;
}

