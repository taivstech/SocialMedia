package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfilePrivacyRequest {
    /**
     * true = PRIVATE, false = PUBLIC
     */
    @NotNull
    @JsonProperty("is_private")
    private Boolean isPrivate;
}

