package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.ProfileService;
import com.taivs.socialmedia.dtos.request.UserUpdateRequest;
import com.taivs.socialmedia.dtos.request.OnlineVisibilityRequest;
import com.taivs.socialmedia.dtos.request.ProfilePrivacyRequest;
import com.taivs.socialmedia.dtos.response.FileResponse;
import com.taivs.socialmedia.dtos.response.ProfileResponse;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.repositories.SearchHistoryRepository;
import com.taivs.socialmedia.models.SearchHistory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final PostRepository postRepository;
    private final FileService fileService;
    private final PresenceService presenceService;
    private final SearchHistoryRepository searchHistoryRepository;

    public ProfileResponse getProfile(UUID userId) {
        log.info("Getting profile for user: {}", userId);
        
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        return mapToProfileResponse(user, getCurrentUserIdOrNull());
    }

    public ProfileResponse getProfileByUsername(String username) {
        log.info("Getting profile for username: {}", username);
        
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        return mapToProfileResponse(user, getCurrentUserIdOrNull());
    }

    public List<ProfileResponse> searchProfiles(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        
        log.info("Searching profiles with keyword: {}", keyword);

        // Track search history for recommendation system
        UUID currentUserId = getCurrentUserIdOrNull();
        if (currentUserId != null) {
            searchHistoryRepository.save(SearchHistory.builder()
                    .userId(currentUserId)
                    .searchQuery(keyword.trim())
                    .build());
        }
        
        return userRepository.findByUsernameContainingIgnoreCaseOrFullNameContainingIgnoreCase(
                        keyword, keyword)
                .stream()
                .filter(User::getIsActive)
                .map(u -> mapToProfileResponse(u, currentUserId))
                .toList();
    }

    public List<ProfileResponse> getAllProfiles() {
        return userRepository.findAll()
                .stream()
                .map(u -> mapToProfileResponse(u, getCurrentUserIdOrNull()))
                .toList();
    }

    public ProfileResponse getMyProfile() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Getting my profile for user: {}", userId);
        
        return mapToProfileResponse(
                userRepository.findById(userUuid).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED)),
                userUuid
        );
    }

    @Transactional
    public ProfileResponse updateMyProfile(UserUpdateRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Updating profile for user: {}", userId);
        
        User user = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName().trim());
        }

        if (request.getDob() != null) {
            user.setDob(request.getDob());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }

        userRepository.save(user);
        
        log.info("Profile updated successfully for user: {}", userId);

        return mapToProfileResponse(user, userUuid);
    }

    @Transactional
    public ProfileResponse updateAvatar(MultipartFile file) throws IOException {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Updating avatar for user: {}", userId);
        
        User user = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        FileResponse fileResponse = fileService.uploadFile(file);

        user.setProfilePicture(fileResponse.getUrl());
        userRepository.save(user);
        
        log.info("Avatar updated successfully for user: {}", userId);

        return mapToProfileResponse(user, userUuid);
    }

    @Transactional
    public ProfileResponse updateCoverPhoto(MultipartFile file) throws IOException {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        
        log.info("Updating cover photo for user: {}", userId);
        
        User user = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        FileResponse fileResponse = fileService.uploadFile(file);

        user.setCoverPhoto(fileResponse.getUrl());
        userRepository.save(user);
        
        log.info("Cover photo updated successfully for user: {}", userId);

        return mapToProfileResponse(user, userUuid);
    }


    @Transactional
    public ProfileResponse updatePrivacy(ProfilePrivacyRequest request) {
        UUID currentUserId = UUID.fromString(SecurityContextHolder.getContext().getAuthentication().getName());
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        user.setIsPrivate(Boolean.TRUE.equals(request.getIsPrivate()));
        userRepository.save(user);

        return mapToProfileResponse(user, currentUserId);
    }

    private ProfileResponse mapToProfileResponse(User user, UUID viewerId) {
        boolean isPrivate = Boolean.TRUE.equals(user.getIsPrivate());
        boolean isSelf = viewerId != null && user.getId().equals(viewerId);

        boolean isFollowing = false;
        boolean isRequested = false;
        boolean isFollowedBy = false;

        if (viewerId != null && !isSelf) {
            isFollowing = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    viewerId, user.getId(), FollowStatus.ACCEPTED);
            isRequested = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    viewerId, user.getId(), FollowStatus.PENDING);
            isFollowedBy = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    user.getId(), viewerId, FollowStatus.ACCEPTED);
        }

        boolean canViewContent = !isPrivate || isSelf || isFollowing;

        long followersCount = followRepository.countByFollowedUserIdAndStatus(user.getId(), FollowStatus.ACCEPTED);
        long followingCount = followRepository.countByFollowerIdAndStatus(user.getId(), FollowStatus.ACCEPTED);
        long postsCount = postRepository.countByAuthorId(user.getId());

        return ProfileResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .dob(user.getDob())
                .bio(user.getBio())
                .profilePicture(user.getProfilePicture())
                .coverPhoto(user.getCoverPhoto())
                .location(user.getLocation())
                .showOnline(user.getShowOnline())
                .isPrivate(isPrivate)
                .followersCount(followersCount)
                .followingCount(followingCount)
                .postsCount(postsCount)
                .isFollowing(isSelf ? false : isFollowing)
                .isRequested(isSelf ? false : isRequested)
                .isFollowedBy(isSelf ? false : isFollowedBy)
                .canViewContent(canViewContent)
                .build();
    }

    private UUID getCurrentUserIdOrNull() {
        try {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || auth.getName() == null) return null;
            return UUID.fromString(auth.getName());
        } catch (Exception e) {
            return null;
        }
    }

    @Transactional
    public ProfileResponse updateOnlineVisibility(OnlineVisibilityRequest request) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);

        User user = userRepository.findById(userUuid)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        user.setShowOnline(request.getShowOnline());
        userRepository.save(user);

        presenceService.setVisibilityPreference(user.getId(), Boolean.TRUE.equals(request.getShowOnline()));
        return mapToProfileResponse(user, userUuid);
    }
}



