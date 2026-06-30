package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendFollowRequestRequest {

    @NotNull(message = "Followed user ID is required")
    @JsonProperty("followed_user_id")
    @JsonAlias({"followedUserId", "userId"})
    private UUID followedUserId;
}

