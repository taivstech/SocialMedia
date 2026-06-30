package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.UserService;
import com.taivs.socialmedia.dtos.request.ChangeEmailRequest;
import com.taivs.socialmedia.dtos.request.ChangePasswordRequest;
import com.taivs.socialmedia.dtos.request.SetPasswordRequest;
import com.taivs.socialmedia.dtos.request.UserCreationRequest;
import com.taivs.socialmedia.dtos.request.UserUpdateRequest;
import com.taivs.socialmedia.dtos.response.UserResponse;
import com.taivs.socialmedia.models.Role;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.RoleRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final RedisTemplate<String, Object> redisTemplate;
    private final EmailService emailService;
    private final FileService fileService;

    @Transactional
    public UserResponse createUser(UserCreationRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new AppException(ErrorCode.USER_EXISTED);
        }
        if (request.getEmail() != null && userRepository.existsByEmail(request.getEmail())) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        Set<Role> roles = new HashSet<>();
        roleRepository.findByName("USER").ifPresent(roles::add);

        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .fullName(request.getFullName())
                .location(request.getLocation())
                .dob(request.getDob())
                .isActive(true)
                .followersCount(0)
                .following_Count(0)
                .connections(0)
                .roles(roles.isEmpty() ? null : roles)
                .build();

        User saved = userRepository.save(user);
        setPasswordChangeTimestamp(saved.getId());

        // Only welcome email (no verification flow)
        if (saved.getEmail() != null && !saved.getEmail().isBlank()) {
            emailService.sendWelcomeEmail(saved.getEmail(), saved.getUsername());
        }

        return toUserResponse(saved);
    }

    public UserResponse getMyInfo() {
        UUID userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return toUserResponse(user);
    }

    public List<UserResponse> getUsers() {
        return userRepository.findAll().stream().map(this::toUserResponse).toList();
    }

    public UserResponse getUser(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return toUserResponse(user);
    }

    public UserResponse findByUserName(String userName) {
        User user = userRepository.findByUsername(userName)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        return toUserResponse(user);
    }

    @Transactional
    public UserResponse updateUser(UUID userId, UserUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (request.getFullName() != null)
            user.setFullName(request.getFullName().trim());
        if (request.getBio() != null)
            user.setBio(request.getBio());
        if (request.getDob() != null)
            user.setDob(request.getDob());

        // Handle profile picture update
        if (request.getProfilePicture() != null && !request.getProfilePicture().equals(user.getProfilePicture())) {
            // If new fileId is provided, delete old one
            if (request.getProfilePictureFileId() != null) {
                if (user.getProfilePictureFileId() != null) {
                    fileService.deleteFile(user.getProfilePictureFileId());
                }
                user.setProfilePictureFileId(request.getProfilePictureFileId());
            }
            user.setProfilePicture(request.getProfilePicture());
        }

        // Handle cover photo update
        if (request.getCoverPhoto() != null && !request.getCoverPhoto().equals(user.getCoverPhoto())) {
            // If new fileId is provided, delete old one
            if (request.getCoverPhotoFileId() != null) {
                if (user.getCoverPhotoFileId() != null) {
                    fileService.deleteFile(user.getCoverPhotoFileId());
                }
                user.setCoverPhotoFileId(request.getCoverPhotoFileId());
            }
            user.setCoverPhoto(request.getCoverPhoto());
        }

        userRepository.save(user);
        return toUserResponse(user);
    }

    @Transactional
    public void deleteUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        invalidateAllUserTokens(userId);
        userRepository.delete(user);
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        UUID userId = getCurrentUserId();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (user.getPasswordHash() == null) {
            throw new AppException(ErrorCode.OAUTH2_USER_NO_PASSWORD);
        }

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.INVALID_PASSWORD);
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        setPasswordChangeTimestamp(userId);
        invalidateAllUserTokens(userId);
    }

    @Transactional
    public void setPassword(SetPasswordRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Confirm password does not match");
        }

        UUID userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (user.getPasswordHash() != null) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Password is already set");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        userRepository.save(user);

        setPasswordChangeTimestamp(userId);
        invalidateAllUserTokens(userId);
    }

    /**
     * Change email immediately (no verification flow).
     * Requires current password to prevent takeover.
     */
    @Transactional
    public UserResponse changeEmail(ChangeEmailRequest request) {
        UUID userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (user.getPasswordHash() == null) {
            throw new AppException(ErrorCode.OAUTH2_USER_NO_PASSWORD);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new AppException(ErrorCode.INVALID_PASSWORD);
        }

        if (userRepository.existsByEmail(request.getNewEmail())) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        user.setEmail(request.getNewEmail());
        userRepository.save(user);

        // Security: invalidate sessions when email changes
        invalidateAllUserTokens(userId);

        return toUserResponse(user);
    }

    // ============================================================
    // Redis helpers (auth refresh + blacklist integration)
    // ============================================================

    private void setPasswordChangeTimestamp(UUID userId) {
        redisTemplate.opsForValue().set("pwd_changed:" + userId, String.valueOf(System.currentTimeMillis()), 30,
                TimeUnit.DAYS);
    }

    private void invalidateAllUserTokens(UUID userId) {
        // This matches the simplified single-session keys used by AuthenticationService
        try {
            redisTemplate.delete("access:" + userId);
            redisTemplate.delete("refresh:" + userId);
        } catch (Exception e) {
            log.warn("Failed to invalidate tokens for userId {}", userId, e);
        }
    }

    private UUID getCurrentUserId() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return UUID.fromString(userId);
    }

    private UserResponse toUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .showOnline(user.getShowOnline())
                .bio(user.getBio())
                .dob(user.getDob())
                .profilePicture(user.getProfilePicture())
                .coverPhoto(user.getCoverPhoto())
                .location(user.getLocation())
                .roles(null)
                .build();
    }
}


