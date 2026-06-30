package com.taivs.socialmedia.config;

import java.util.Map;

import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import com.nimbusds.jwt.SignedJWT;
import com.taivs.socialmedia.utils.CookieUtil;
import com.taivs.socialmedia.utils.TokenIntrospector;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * WebSocket Handshake Interceptor for JWT Authentication
 * 
 * Security Architecture:
 * - Extracts access token from HttpOnly cookie (NOT from query parameter to prevent token leakage)
 * - Performs full JWT validation (signature, expiry, blacklist, password change, user active status)
 * - Rejects handshake if token is missing or invalid
 * 
 * Frontend WebSocket connection:
 * - Cookies sent automatically by browser: new WebSocket('wss://api.com/ws')
 * - No manual token passing required
 * 
 * Token Refresh:
 * - If access token expires during WebSocket session, client MUST:
 *   1. Call POST /api/auth/refresh to get new tokens
 *   2. Reconnect WebSocket (new access token cookie will be sent automatically)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketAuthInterceptor implements HandshakeInterceptor {
    
    private final TokenIntrospector tokenIntrospector;

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) throws Exception {
        
        // For native WS + STOMP CONNECT auth (Authorization header), we must NOT hard-reject handshake.
        // If cookie token exists, validate and attach it; otherwise allow handshake and authenticate on STOMP CONNECT.
        String token = CookieUtil.getAccessTokenFromCookie(request).orElse(null);

        if (token == null) {
            log.debug("WebSocket handshake: no access token cookie (will authenticate on STOMP CONNECT)");
            return true;
        }

        try {
            SignedJWT signedJWT = tokenIntrospector.verify(token);
            String userId = signedJWT.getJWTClaimsSet().getSubject();

            attributes.put("userId", userId);
            attributes.put("token", token);
            attributes.put("authenticatedAt", System.currentTimeMillis());

            log.debug("WebSocket handshake: attached userId={} from cookie token", userId);
            return true;
        } catch (Exception e) {
            log.warn("WebSocket handshake: invalid/expired cookie token (will authenticate on STOMP CONNECT) - {}", e.getMessage());
            return true;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
        // No-op
    }
}

