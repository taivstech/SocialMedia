package com.taivs.socialmedia.dtos.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for outbound OAuth2 (SPA -> Google) state issuance.
 * The SPA must include the returned state in the authorization request,
 * then send back {state, state_signature} during code exchange to prevent CS
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboundOAuthStateResponse {
    private String state;

    @JsonProperty("state_signature")
    private String stateSignature;

    @JsonProperty("expires_in_seconds")
    private long expiresInSeconds;
}

