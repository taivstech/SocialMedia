package com.taivs.socialmedia.utils;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.experimental.UtilityClass;
import org.springframework.http.ResponseCookie;

import java.util.Arrays;
import java.util.Optional;

@UtilityClass
public class CookieUtil {

    private static final String REFRESH_TOKEN_COOKIE_NAME = "refreshToken";
    private static final String ACCESS_TOKEN_COOKIE_NAME = "accessToken";
    
    private static final int REFRESH_TOKEN_MAX_AGE = 7 * 24 * 60 * 60; // 7 days in seconds
    private static final int ACCESS_TOKEN_MAX_AGE = 15 * 60; // 15 minutes in seconds

    /**
     * Set refresh token as HttpOnly cookie
     */
    public static void setRefreshTokenCookie(HttpServletRequest request, HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(isSecureRequest(request))
                .sameSite("Strict")
                .path("/")
                .maxAge(REFRESH_TOKEN_MAX_AGE)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
    }

    /**
     * Get refresh token from cookie
     */
    public static Optional<String> getRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }
        return Arrays.stream(request.getCookies())
                .filter(cookie -> REFRESH_TOKEN_COOKIE_NAME.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }

    /**
     * Delete refresh token cookie
     */
    public static void deleteRefreshTokenCookie(HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(isSecureRequest(request))
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
    }

    /**
     * Set access token as HttpOnly cookie (for WebSocket support)
     * Dual-channel: access token is also returned in response body for Authorization header
     */
    public static void setAccessTokenCookie(HttpServletRequest request, HttpServletResponse response, String accessToken) {
        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE_NAME, accessToken)
                .httpOnly(true)
                .secure(isSecureRequest(request))
                .sameSite("Strict")
                .path("/")
                .maxAge(ACCESS_TOKEN_MAX_AGE)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
    }

    /**
     * Get access token from cookie (used by WebSocket and as fallback for HTTP)
     */
    public static Optional<String> getAccessTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return Optional.empty();
        }

        return Arrays.stream(request.getCookies())
                .filter(cookie -> ACCESS_TOKEN_COOKIE_NAME.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }

    /**
     * Get access token from cookie (overload for ServerHttpRequest - used by WebSocket)
     */
    public static Optional<String> getAccessTokenFromCookie(org.springframework.http.server.ServerHttpRequest request) {
        var cookies = request.getHeaders().get("Cookie");
        if (cookies == null || cookies.isEmpty()) {
            return Optional.empty();
        }

        // Parse Cookie header: "name1=value1; name2=value2; ..."
        for (String cookieHeader : cookies) {
            String[] cookiePairs = cookieHeader.split(";");
            for (String cookiePair : cookiePairs) {
                String[] keyValue = cookiePair.trim().split("=", 2);
                if (keyValue.length == 2 && ACCESS_TOKEN_COOKIE_NAME.equals(keyValue[0])) {
                    return Optional.of(keyValue[1]);
                }
            }
        }

        return Optional.empty();
    }

    /**
     * Delete access token cookie
     */
    public static void deleteAccessTokenCookie(HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(ACCESS_TOKEN_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(isSecureRequest(request))
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();

        response.addHeader("Set-Cookie", cookie.toString());
    }

    private static boolean isSecureRequest(HttpServletRequest request) {
        // Support reverse proxies (nginx, ingress...) while still working locally over HTTP
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        if (forwardedProto != null && !forwardedProto.isBlank()) {
            return "https".equalsIgnoreCase(forwardedProto.trim());
        }
        return request.isSecure();
    }
}
