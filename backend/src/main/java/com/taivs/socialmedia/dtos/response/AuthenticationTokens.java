package com.taivs.socialmedia.dtos.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Internal auth result containing both access + refresh tokens.
 * Refresh token is sensitive and must NOT be exposed to client JSON; it is set via HttpOnly cookie.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthenticationTokens {
    private String accessToken;
    private String refreshToken;
    private boolean authenticated;
}

