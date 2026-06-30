package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.AuthenticationService;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.taivs.socialmedia.dtos.request.*;
import com.taivs.socialmedia.dtos.response.AuthenticationTokens;
import com.taivs.socialmedia.dtos.response.IntrospectResponse;
import com.taivs.socialmedia.dtos.response.OutboundOAuthStateResponse;
import com.taivs.socialmedia.models.Role;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.models.UserIdentity;
import com.taivs.socialmedia.enums.AuthProviderType;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.RoleRepository;
import com.taivs.socialmedia.repositories.UserIdentityRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.utils.TokenIntrospector;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.text.ParseException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthenticationServiceImpl implements AuthenticationService {

    private final UserRepository userRepository;
    private final UserIdentityRepository userIdentityRepository;
    private final RoleRepository roleRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final AuthenticationManager authenticationManager;
    private final TokenIntrospector tokenIntrospector;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @NonFinal
    @Value("${jwt.signerKey}")
    protected String SIGNER_KEY;

    @NonFinal
    @Value("${jwt.access-token-expiration-minutes}")
    protected long ACCESS_TOKEN_EXPIRATION_MINUTES;

    @NonFinal
    @Value("${jwt.refresh-token-expiration-days}")
    protected long REFRESH_TOKEN_EXPIRATION_DAYS;

    @NonFinal
    @Value("${app.email.password-reset.expiration-minutes:30}")
    protected long passwordResetExpirationMinutes;

    @NonFinal
    @Value("${spring.security.oauth2.client.registration.google.client-id}")
    protected String googleClientId;

    @NonFinal
    @Value("${spring.security.oauth2.client.registration.google.client-secret}")
    protected String googleClientSecret;

    @NonFinal
    @Value("${OUTBOUND_IDENTITY_REDIRECT_URI:http://localhost:3000/authenticate}")
    protected String frontendRedirectUri;

    private final RestTemplate restTemplate = new RestTemplate();

        public OutboundOAuthStateResponse issueOutboundOAuthState() {
        String state = UUID.randomUUID().toString();
        // Minimal signed state so SPA always gets a verifiable payload format.
        String stateSignature = Base64.getUrlEncoder().withoutPadding()
            .encodeToString((state + ":" + SIGNER_KEY).getBytes());

        return OutboundOAuthStateResponse.builder()
            .state(state)
            .stateSignature(stateSignature)
            .expiresInSeconds(300)
            .build();
        }

    public IntrospectResponse introspect(IntrospectRequest request) throws JOSEException, ParseException {
        return tokenIntrospector.introspect(request.getToken());
    }

    public AuthenticationTokens authenticate(AuthenticationRequest request) {
        var user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (user.getPasswordHash() == null) {
            throw new AppException(ErrorCode.OAUTH2_USER_NO_PASSWORD);
        }

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (AuthenticationException ex) {
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AppException(ErrorCode.USER_NOT_ACTIVE);
        }

        Map<String, String> tokens = generateTokens(user);
        persistSessionTokens(user.getId(), tokens.get("accessToken"), tokens.get("refreshToken"));

        return AuthenticationTokens.builder()
                .accessToken(tokens.get("accessToken"))
                .refreshToken(tokens.get("refreshToken"))
                .authenticated(true)
                .build();
    }

    /**
     * Backward-compatible helper used by Spring Security OAuth2 success handler.
     * (Single-session, no multi-device)
     */
    public Map<String, String> generateTokensForOAuth2(User user, HttpServletRequest httpRequest) {
        return generateTokens(user);
    }

    /**
     * Backward-compatible helper used by Spring Security OAuth2 success handler.
     */
    public void persistSessionTokens(User user, String accessToken, String refreshToken) {
        if (user == null) return;
        persistSessionTokens(user.getId(), accessToken, refreshToken);
    }

    public void logout(String accessToken, String refreshToken) throws ParseException, JOSEException {
        // Verify access token
        SignedJWT access = tokenIntrospector.verify(accessToken);
        String userId = access.getJWTClaimsSet().getSubject();

        // Blacklist the access token
        blacklistToken(accessToken, "access", access.getJWTClaimsSet().getExpirationTime());

        // Verify and blacklist refresh token if provided
        if (refreshToken != null && !refreshToken.isBlank()) {
            try {
                SignedJWT refresh = tokenIntrospector.verifyRefreshToken(refreshToken);
                String refreshUserId = refresh.getJWTClaimsSet().getSubject();
                
                // Ensure both tokens belong to the same user
                if (!userId.equals(refreshUserId)) {
                    throw new AppException(ErrorCode.UNAUTHENTICATED);
                }
                
                // Blacklist refresh token
                blacklistToken(refreshToken, "refresh", refresh.getJWTClaimsSet().getExpirationTime());
            } catch (Exception e) {
                log.warn("Failed to verify refresh token during logout for userId {}", userId, e);
            }
        }

        // Delete refresh token from Redis
        String refreshKey = "refresh:" + userId;
        redisTemplate.delete(refreshKey);
    }

    public AuthenticationTokens refreshToken(String refreshToken, String accessToken) throws ParseException, JOSEException {
        // Verify refresh token
        SignedJWT refreshJwt = tokenIntrospector.verifyRefreshToken(refreshToken);
        String userId = refreshJwt.getJWTClaimsSet().getSubject();

        // Blacklist old access token if provided (optional but recommended)
        if (accessToken != null && !accessToken.isBlank()) {
            try {
                SignedJWT accessJwt = SignedJWT.parse(accessToken);
                String accessUserId = accessJwt.getJWTClaimsSet().getSubject();
                
                // Ensure both tokens belong to the same user
                if (!userId.equals(accessUserId)) {
                    throw new AppException(ErrorCode.UNAUTHENTICATED);
                }
                
                // Blacklist old access token
                Date expiryTime = accessJwt.getJWTClaimsSet().getExpirationTime();
                blacklistToken(accessToken, "access", expiryTime);
            } catch (Exception e) {
                log.warn("Failed to blacklist old access token during refresh for userId {}", userId, e);
            }
        }

        // Blacklist old refresh token (prevent reuse)
        blacklistToken(refreshToken, "refresh", refreshJwt.getJWTClaimsSet().getExpirationTime());

        // Delete old refresh token from Redis
        String refreshKey = "refresh:" + userId;
        redisTemplate.delete(refreshKey);

        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHENTICATED));

        // Check if user is still active
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AppException(ErrorCode.USER_NOT_ACTIVE);
        }

        // Generate new tokens
        Map<String, String> tokens = generateTokens(user);
        persistSessionTokens(user.getId(), tokens.get("accessToken"), tokens.get("refreshToken"));

        return AuthenticationTokens.builder()
                .accessToken(tokens.get("accessToken"))
                .refreshToken(tokens.get("refreshToken"))
                .authenticated(true)
                .build();
    }

    // ============================================================
    // Password reset (Redis-backed token)
    // ============================================================

    public void forgotPassword(String email) {
        if (email == null || email.isBlank()) return;

        userRepository.findByEmail(email).ifPresent(user -> {
            String token = UUID.randomUUID().toString();
            String key = "pwd_reset:" + token;

            redisTemplate.opsForValue().set(
                    key,
                    user.getId().toString(),
                    passwordResetExpirationMinutes,
                    TimeUnit.MINUTES
            );

            emailService.sendPasswordResetEmail(user.getEmail(), user.getUsername(), token);
        });
    }

    @Transactional
    public void resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) throw new AppException(ErrorCode.INVALID_TOKEN);
        String key = "pwd_reset:" + token;

        Object userIdObj = redisTemplate.opsForValue().get(key);
        if (userIdObj == null) throw new AppException(ErrorCode.INVALID_TOKEN);

        UUID userId = UUID.fromString(userIdObj.toString());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        redisTemplate.delete(key);
        
        // Store password change timestamp - this will invalidate all existing tokens
        redisTemplate.opsForValue().set("pwd_changed:" + userId, String.valueOf(System.currentTimeMillis()), 30, TimeUnit.DAYS);

        // Invalidate refresh token for security (access tokens will be invalidated by pwd_changed check)
        redisTemplate.delete("refresh:" + userId);
    }

    // ============================================================
    // OAuth2 PKCE code exchange (Google)
    // ============================================================

    public AuthenticationTokens authenticateWithOAuth2Code(ExchangeTokenRequest request, HttpServletRequest httpRequest) {
        try {
            Map<String, Object> tokenResp = exchangeCodeForTokens(request);
            String accessToken = (String) tokenResp.get("access_token");
            if (accessToken == null) throw new AppException(ErrorCode.UNAUTHENTICATED);

            Map<String, Object> profile = fetchGoogleProfile(accessToken);
            String googleId = (String) profile.get("sub");
            String email = (String) profile.get("email");
            String name = (String) profile.get("name");
            String picture = (String) profile.get("picture");

            if (googleId == null) throw new AppException(ErrorCode.UNAUTHENTICATED);

            User user = findOrCreateOAuthUser(googleId, email, name, picture);

            Map<String, String> tokens = generateTokens(user);
            persistSessionTokens(user.getId(), tokens.get("accessToken"), tokens.get("refreshToken"));

            return AuthenticationTokens.builder()
                    .accessToken(tokens.get("accessToken"))
                    .refreshToken(tokens.get("refreshToken"))
                    .authenticated(true)
                    .build();
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("OAuth2 code exchange failed", e);
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
    }

    private Map<String, Object> exchangeCodeForTokens(ExchangeTokenRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        String redirectUri = frontendRedirectUri;
        if (request.getRedirectUri() != null && !request.getRedirectUri().isBlank()) {
            redirectUri = request.getRedirectUri().trim();
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("code", request.getCode());
        form.add("client_id", googleClientId);
        form.add("client_secret", googleClientSecret);
        form.add("redirect_uri", redirectUri);
        form.add("grant_type", "authorization_code");
        if (request.getCodeVerifier() != null) {
            form.add("code_verifier", request.getCodeVerifier());
        }

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(form, headers);

        // Google token endpoint
        @SuppressWarnings("unchecked")
        Map<String, Object> resp = (Map<String, Object>) (Map<?, ?>) restTemplate.postForObject(
                "https://oauth2.googleapis.com/token",
                entity,
                Map.class
        );
        return resp;
    }

    private Map<String, Object> fetchGoogleProfile(String googleAccessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(googleAccessToken);
        HttpEntity<Void> entity = new HttpEntity<>(headers);
        @SuppressWarnings("unchecked")
        Map<String, Object> profile = (Map<String, Object>) (Map<?, ?>) restTemplate.postForObject(
                "https://www.googleapis.com/oauth2/v3/userinfo",
                entity,
                Map.class
        );
        return profile;
    }

    @Transactional
    private User findOrCreateOAuthUser(String googleId, String email, String name, String picture) {
        Optional<UserIdentity> existing = userIdentityRepository.findByProviderAndProviderUserId(AuthProviderType.GOOGLE, googleId);
        if (existing.isPresent()) {
            User user = existing.get().getUser();
            updateOAuthProfileIfNeeded(user, name, picture, email);
            return userRepository.save(user);
        }

        // Try by email (link existing user)
        if (email != null) {
            Optional<User> byEmail = userRepository.findByEmail(email);
            if (byEmail.isPresent()) {
                User user = byEmail.get();
                updateOAuthProfileIfNeeded(user, name, picture, email);
                User saved = userRepository.save(user);
                createUserIdentity(saved, AuthProviderType.GOOGLE, googleId, email);
                return saved;
            }
        }

        // Create new OAuth user
        Set<Role> roles = new HashSet<>();
        roleRepository.findByName("USER").ifPresent(roles::add);

        User user = User.builder()
                .username(generateUsernameFromEmailOrId(email, googleId))
                .email(email)
                .fullName(name)
                .profilePicture(picture)
                .passwordHash(null)
                .isActive(true)
                .followersCount(0)
                .following_Count(0)
                .connections(0)
                .roles(roles.isEmpty() ? null : roles)
                .build();

        User saved = userRepository.save(user);
        createUserIdentity(saved, AuthProviderType.GOOGLE, googleId, email);

        if (saved.getEmail() != null && !saved.getEmail().isBlank()) {
            emailService.sendWelcomeEmail(saved.getEmail(), saved.getUsername());
        }

        return saved;
    }

    private void updateOAuthProfileIfNeeded(User user, String fullName, String picture, String email) {
        if (fullName != null && (user.getFullName() == null || user.getFullName().isBlank())) {
            user.setFullName(fullName);
        }
        if (picture != null && (user.getProfilePicture() == null || user.getProfilePicture().isBlank())) {
            user.setProfilePicture(picture);
        }
        if (email != null && (user.getEmail() == null || user.getEmail().isBlank())) {
            user.setEmail(email);
        }
    }

    private String generateUsernameFromEmailOrId(String email, String providerUserId) {
        if (email != null && email.contains("@")) {
            String base = email.substring(0, email.indexOf("@"));
            return base.length() > 3 ? base : base + "_" + providerUserId.substring(0, 6);
        }
        return "user_" + providerUserId.substring(0, 8);
    }

    private UserIdentity createUserIdentity(User user, AuthProviderType provider, String providerUserId, String providerEmail) {
        UserIdentity userIdentity = new UserIdentity();
        userIdentity.setUser(user);
        userIdentity.setProvider(provider);
        userIdentity.setProviderUserId(providerUserId);
        userIdentity.setProviderEmail(providerEmail);
        userIdentity.setLinkedAt(Instant.now());
        return userIdentityRepository.save(userIdentity);
    }

    private Map<String, String> generateTokens(User user) {
        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", generateToken(user, ACCESS_TOKEN_EXPIRATION_MINUTES, ChronoUnit.MINUTES));
        tokens.put("refreshToken", generateToken(user, REFRESH_TOKEN_EXPIRATION_DAYS, ChronoUnit.DAYS));
        return tokens;
    }

    private String generateToken(User user, long duration, ChronoUnit unit) {
        try {
            JWSHeader header = new JWSHeader(JWSAlgorithm.HS512);
            Instant now = Instant.now();

            Date issueTime = Date.from(now);
            Date expiryTime = Date.from(now.plus(duration, unit));

            List<String> roles = user.getRoles() != null
                    ? user.getRoles().stream().map(Role::getName).toList()
                    : List.of("USER");

            JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                    .subject(user.getId().toString())
                    .issuer("taivs93.com")
                    .issueTime(issueTime)
                    .expirationTime(expiryTime)
                    .jwtID(UUID.randomUUID().toString())
                    .claim("roles", roles)
                    .claim("permissions", List.of())
                    .build();

            SignedJWT signedJWT = new SignedJWT(header, jwtClaimsSet);

            JWSSigner signer = new MACSigner(SIGNER_KEY.getBytes());
            signedJWT.sign(signer);

            return signedJWT.serialize();
        } catch (Exception e) {
            log.error("Error generating token", e);
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }
    }

    private void persistSessionTokens(UUID userId, String accessToken, String refreshToken) {
        // Only store refresh token in Redis (access token is stateless)
        String refreshKey = "refresh:" + userId;

        // Blacklist old refresh token before storing new one
        blacklistOldToken(refreshKey, "refresh");

        if (refreshToken != null) {
            redisTemplate.opsForValue().set(refreshKey, refreshToken, REFRESH_TOKEN_EXPIRATION_DAYS, TimeUnit.DAYS);
        }
    }

    private void blacklistOldToken(String tokenKey, String tokenType) {
        try {
            Object oldToken = redisTemplate.opsForValue().get(tokenKey);
            if (oldToken == null) return;

            String oldTokenStr = oldToken.toString();
            SignedJWT signedJWT = SignedJWT.parse(oldTokenStr);
            Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();
            blacklistToken(oldTokenStr, tokenType, expiryTime);
        } catch (Exception e) {
            log.debug("Error blacklisting old token for key {}", tokenKey, e);
        }
    }

    private void blacklistToken(String token, String tokenType, Date expiryTime) {
        if (token == null || token.isBlank() || expiryTime == null) return;
        long remainingMs = expiryTime.getTime() - System.currentTimeMillis();
        if (remainingMs <= 0) return;

        String blacklistKey = "blacklist:" + tokenType + ":" + token;
        redisTemplate.opsForValue().set(blacklistKey, "revoked", remainingMs, TimeUnit.MILLISECONDS);
    }
}



