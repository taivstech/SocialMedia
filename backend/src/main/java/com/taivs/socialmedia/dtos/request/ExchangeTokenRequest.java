package com.taivs.socialmedia.dtos.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for OAuth2 authorization code exchange (PKCE flow)
 * 
 * Frontend sends this after receiving authorization code from Google
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExchangeTokenRequest {

    @NotBlank(message = "Authorization code is required")
    private String code;

    private String state;

    @JsonProperty("state_signature")
    private String stateSignature;
    
    @JsonProperty("code_verifier")
    private String codeVerifier;

    /**
     * Must match EXACTLY the redirect_uri used in the initial Google authorization request.
     * Example (Vite): http://localhost:5173/authenticate
     */
    @JsonProperty("redirect_uri")
    private String redirectUri;
}

