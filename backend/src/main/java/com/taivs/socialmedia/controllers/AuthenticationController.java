package com.taivs.socialmedia.controllers;

import java.text.ParseException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;

import com.nimbusds.jose.JOSEException;
import com.taivs.socialmedia.dtos.request.AuthenticationRequest;
import com.taivs.socialmedia.dtos.request.ExchangeTokenRequest;
import com.taivs.socialmedia.dtos.request.ForgotPasswordRequest;
import com.taivs.socialmedia.dtos.request.IntrospectRequest;
import com.taivs.socialmedia.dtos.request.RefreshRequest;
import com.taivs.socialmedia.dtos.request.ResetPasswordRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.AuthenticationResponse;
import com.taivs.socialmedia.dtos.response.AuthenticationTokens;
import com.taivs.socialmedia.dtos.response.IntrospectResponse;
import com.taivs.socialmedia.dtos.response.OutboundOAuthStateResponse;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.services.AuthenticationService;
import com.taivs.socialmedia.utils.CookieUtil;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    /**
     * Issue a one-time OAuth2 state (with signature) for SPA outbound login.
     * SPA MUST embed this state into the Google authorization request and send it back during code exchange.
     */
    @GetMapping("/outbound/state")
    ApiResponse<OutboundOAuthStateResponse> issueOutboundState() {
        OutboundOAuthStateResponse result = authenticationService.issueOutboundOAuthState();
        return ApiResponse.<OutboundOAuthStateResponse>builder()
                .code(200)
                .result(result)
                .build();
    }

    @PostMapping("/token")
    ApiResponse<AuthenticationResponse> authenticate(
            @RequestBody AuthenticationRequest authRequest,
            HttpServletRequest request,
            HttpServletResponse response) {
        AuthenticationTokens tokens = authenticationService.authenticate(authRequest);

        // Dual-channel delivery:
        // - Access token: response body (for Authorization header) + cookie (for WebSocket)
        // - Refresh token: cookie only (sensitive + long-lived)
        CookieUtil.setAccessTokenCookie(request, response, tokens.getAccessToken());
        CookieUtil.setRefreshTokenCookie(request, response, tokens.getRefreshToken());
        AuthenticationResponse result = toApiResponse(tokens);
        
        return ApiResponse.<AuthenticationResponse>builder()
                .code(201)
                .result(result)
                .build();
    }

    @PostMapping("/introspect")
    ApiResponse<IntrospectResponse> authenticate(@RequestBody IntrospectRequest request)
            throws ParseException, JOSEException {
        var result = authenticationService.introspect(request);
        return ApiResponse.<IntrospectResponse>builder().result(result).build();
    }

    @PostMapping("/refresh")
    ApiResponse<AuthenticationResponse> authenticate(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestBody(required = false) RefreshRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse)
            throws ParseException, JOSEException {
        
        // Refresh token MUST come from cookie (sensitive + long-lived)
        String refreshToken = CookieUtil.getRefreshTokenFromCookie(httpRequest)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));

        // old access token: prefer Authorization header; fallback to body if present
        String accessToken = extractBearerToken(authorization);
        if ((accessToken == null || accessToken.isBlank()) && request != null) {
            accessToken = request.getAccessToken();
        }

        AuthenticationTokens tokens = authenticationService.refreshToken(refreshToken, accessToken);
        
        // Dual-channel: set both tokens in cookies
        CookieUtil.setAccessTokenCookie(httpRequest, httpResponse, tokens.getAccessToken());
        CookieUtil.setRefreshTokenCookie(httpRequest, httpResponse, tokens.getRefreshToken());
        AuthenticationResponse result = toApiResponse(tokens);
        
        return ApiResponse.<AuthenticationResponse>builder().result(result).build();
    }

    @PostMapping("/logout")
    ApiResponse<Void> logout(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) throws ParseException, JOSEException {
        
        // Access token: short-lived + frequently used -> Authorization header
        String accessToken = extractBearerToken(authorization);
        if (accessToken == null || accessToken.isBlank()) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        // Refresh token MUST come from cookie
        String refreshToken = CookieUtil.getRefreshTokenFromCookie(httpRequest)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));

        authenticationService.logout(accessToken, refreshToken);
        
        // Delete both cookies
        CookieUtil.deleteAccessTokenCookie(httpRequest, httpResponse);
        CookieUtil.deleteRefreshTokenCookie(httpRequest, httpResponse);
        
        return ApiResponse.<Void>builder().build();
    }

    @PostMapping("/forgot-password")
    ApiResponse<Void> forgotPassword(@RequestBody @Valid ForgotPasswordRequest request) {
        authenticationService.forgotPassword(request.getEmail());
        return ApiResponse.<Void>builder()
                .message("If the email exists, a password reset link has been sent")
                .build();
    }

    @PostMapping("/reset-password")
    ApiResponse<Void> resetPassword(@RequestBody @Valid ResetPasswordRequest request) {
        authenticationService.resetPassword(request.getToken(), request.getNewPassword());
        return ApiResponse.<Void>builder()
                .message("Password reset successfully")
                .build();
    }

    /**
     * OAuth2 Code Exchange Endpoint (for frontend PKCE flow)
     * Frontend sends authorization code from Google, backend exchanges it for tokens
     */
    @PostMapping("/outbound/authentication")
    ApiResponse<AuthenticationResponse> exchangeOAuth2Code(
            @RequestBody @Valid ExchangeTokenRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        log.info("OAuth2 code exchange request received");
        AuthenticationTokens tokens = authenticationService.authenticateWithOAuth2Code(request, httpRequest);
        
        // Dual-channel: access token in body + cookie, refresh token in cookie only
        CookieUtil.setAccessTokenCookie(httpRequest, httpResponse, tokens.getAccessToken());
        CookieUtil.setRefreshTokenCookie(httpRequest, httpResponse, tokens.getRefreshToken());
        AuthenticationResponse result = toApiResponse(tokens);
        
        return ApiResponse.<AuthenticationResponse>builder()
                .code(200)
                .result(result)
                .build();
    }

    private String extractBearerToken(String authorization) {
        if (authorization == null) return null;
        String prefix = "Bearer ";
        if (!authorization.startsWith(prefix)) return null;
        return authorization.substring(prefix.length()).trim();
    }

    private AuthenticationResponse toApiResponse(AuthenticationTokens tokens) {
        return AuthenticationResponse.builder()
                .accessToken(tokens.getAccessToken())
                .authenticated(tokens.isAuthenticated())
                .build();
    }
}

