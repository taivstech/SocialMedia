package com.taivs.socialmedia.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.stereotype.Component;

import com.taivs.socialmedia.utils.CookieUtil;

/**
 * Custom BearerTokenResolver that supports dual-channel token delivery:
 * 
 * 1. Authorization header (preferred for HTTP APIs)
 *    - Standard RESTful approach
 *    - Frontend uses: Authorization: Bearer <access_token>
 * 
 * 2. HttpOnly cookie (fallback, required for WebSocket)
 *    - Automatically sent by browser
 *    - Secure against XSS (httpOnly flag)
 *    - Protected against CSRF (SameSite=Strict)
 * 
 * Resolution Order:
 * - Check Authorization header first (standard practice)
 * - If not found, check access token cookie
 * - If neither found, return null (unauthenticated)
 * 
 * This enables:
 * - HTTP APIs: Use Authorization header (from response body)
 * - WebSocket: Use cookie (sent automatically)
 * - Mixed environments: Works for both
 */
@Component
@Slf4j
public class CookieBearerTokenResolver implements BearerTokenResolver {

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    public String resolve(HttpServletRequest request) {
        // 1. Try Authorization header first (preferred)
        String authorizationHeader = request.getHeader("Authorization");
        if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
            String token = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                log.debug("Token resolved from Authorization header");
                return token;
            }
        }

        // 2. Fallback to cookie (for WebSocket support and cookie-only clients)
        String cookieToken = CookieUtil.getAccessTokenFromCookie(request).orElse(null);
        if (cookieToken != null && !cookieToken.isEmpty()) {
            log.debug("Token resolved from cookie");
            return cookieToken;
        }

        // 3. No token found
        log.debug("No bearer token found in request");
        return null;
    }
}
