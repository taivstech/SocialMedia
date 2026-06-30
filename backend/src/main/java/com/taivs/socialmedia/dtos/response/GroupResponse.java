package com.taivs.socialmedia.dtos.response;

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GroupResponse {
    private UUID id;
    private String name;
    private String description;
    @JsonProperty("avatar_url")
    private String avatarUrl;
    @JsonProperty("cover_url")
    private String coverUrl;
    private String privacy;
    @JsonProperty("created_by_id")
    private UUID createdById;
    @JsonProperty("created_by_username")
    private String createdByUsername;
    @JsonProperty("member_count")
    private Integer memberCount;
    @JsonProperty("is_member")
    private Boolean isMember;
    @JsonProperty("is_admin")
    private Boolean isAdmin;
    @JsonProperty("created_at")
    private Instant createdAt;
}

