package com.taivs.socialmedia.utils;

import java.text.ParseException;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.SignedJWT;
import com.taivs.socialmedia.dtos.response.IntrospectResponse;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class TokenIntrospector {

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserRepository userRepository;

    @Value("${jwt.signerKey}")
    private String signerKey;

    public IntrospectResponse introspect(String token) throws JOSEException, ParseException {
        boolean valid = true;
        UUID userId = null;
        try {
            SignedJWT signedJWT = verify(token);
            userId = UUID.fromString(signedJWT.getJWTClaimsSet().getSubject());
        } catch (AppException ex) {
            valid = false;
        }
        return IntrospectResponse.builder().userId(userId).valid(valid).build();
    }

    public SignedJWT verify(String token) throws JOSEException, ParseException {
        return verifyAndEnsureActive(token, true);
    }

    public SignedJWT verifyRefreshToken(String token) throws JOSEException, ParseException {
        return verifyAndEnsureActive(token, false);
    }

    private SignedJWT verifyAndEnsureActive(String token, boolean accessToken) throws JOSEException, ParseException {
        if (token == null || token.isBlank()) {
            log.warn("Token verification failed: token is null or blank");
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        // Check blacklist - separate for access and refresh tokens
        String tokenType = accessToken ? "access" : "refresh";
        String blacklistKey = "blacklist:" + tokenType + ":" + token;
        Object blacklisted = redisTemplate.opsForValue().get(blacklistKey);
        if (blacklisted != null) {
            log.warn("{} token verification failed: token is blacklisted", tokenType);
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        JWSVerifier verifier = new MACVerifier(signerKey.getBytes());
        SignedJWT signedJWT = SignedJWT.parse(token);

        Date expiryTime = signedJWT.getJWTClaimsSet().getExpirationTime();
        boolean verified = signedJWT.verify(verifier);

        if (!verified || expiryTime.before(new Date())) {
            log.warn("Token is invalid or expired");
            throw new AppException(ErrorCode.UNAUTHENTICATED);
        }

        String userId = signedJWT.getJWTClaimsSet().getSubject();

        // Multi-device support:
        // - Access tokens are verified by signature/expiry + blacklist (no Redis presence check)
        // - Refresh token must be present in Redis Set: refresh:{userId}
        if (!accessToken) {
            String tokenKey = "refresh:" + userId;
            Boolean isMember = redisTemplate.opsForSet().isMember(tokenKey, token);
            if (isMember == null || !isMember) {
                log.warn("Refresh token verification failed: token not found in Redis Set (userId: {})", userId);
                throw new AppException(ErrorCode.UNAUTHENTICATED);
            }
        }

        // Check password change timestamp
        Date tokenIssuedAt = signedJWT.getJWTClaimsSet().getIssueTime();
        Object passwordChangedAtObj = redisTemplate.opsForValue().get("pwd_changed:" + userId);
        
        if (passwordChangedAtObj != null) {
            try {
                long passwordChangedAt = Long.parseLong(passwordChangedAtObj.toString());
                long tokenIssuedAtMs = tokenIssuedAt.getTime();
                
                if (tokenIssuedAtMs < passwordChangedAt) {
                    log.warn("Token issued before password change - invalidating token for userId: {}", userId);
                    throw new AppException(ErrorCode.UNAUTHENTICATED);
                }
            } catch (NumberFormatException e) {
                log.error("Invalid password change timestamp format for userId: {}", userId);
            }
        }

        // Check if user is still active
        Optional<User> userOpt = userRepository.findById(UUID.fromString(userId));
        if (userOpt.isEmpty()) {
            log.warn("Token verification failed: user not found for userId: {}", userId);
            throw new AppException(ErrorCode.USER_NOT_EXISTED);
        }
        
        User user = userOpt.get();
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            log.warn("Token verification failed: user is not active for userId: {}", userId);
            throw new AppException(ErrorCode.USER_NOT_ACTIVE);
        }

        log.debug("Token verified successfully for userId: {}", userId);
        return signedJWT;
    }
}

