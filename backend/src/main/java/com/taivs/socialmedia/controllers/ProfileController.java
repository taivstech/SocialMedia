package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.UserUpdateRequest;
import com.taivs.socialmedia.dtos.request.OnlineVisibilityRequest;
import com.taivs.socialmedia.dtos.request.ProfilePrivacyRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.ProfileResponse;
import com.taivs.socialmedia.services.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/profiles")
@RequiredArgsConstructor
@Slf4j
public class ProfileController {

    private final ProfileService profileService;

    /**
     * Get profile by user ID
     * GET /api/profiles/{userId}
     */
    @GetMapping("/{userId}")
    public ApiResponse<ProfileResponse> getProfile(@PathVariable UUID userId) {
        log.info("Get profile request for user: {}", userId);
        
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.getProfile(userId))
                .build();
    }

    /**
     * Get profile by username
     * GET /api/profiles/username/{username}
     */
    @GetMapping("/username/{username}")
    public ApiResponse<ProfileResponse> getProfileByUsername(@PathVariable String username) {
        log.info("Get profile request for username: {}", username);
        
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.getProfileByUsername(username))
                .build();
    }

    /**
     * Search profiles
     * GET /api/profiles/search?keyword=john
     */
    @GetMapping("/search")
    public ApiResponse<List<ProfileResponse>> searchProfiles(@RequestParam String keyword) {
        log.info("Search profiles request with keyword: {}", keyword);
        
        return ApiResponse.<List<ProfileResponse>>builder()
                .result(profileService.searchProfiles(keyword))
                .build();
    }

    /**
     * Get all profiles (Admin only)
     * GET /api/profiles
     */
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ApiResponse<List<ProfileResponse>> getAllProfiles() {
        log.info("Get all profiles request");
        
        return ApiResponse.<List<ProfileResponse>>builder()
                .result(profileService.getAllProfiles())
                .build();
    }

    /**
     * Get my profile
     * GET /api/profiles/me
     */
    @GetMapping("/me")
    public ApiResponse<ProfileResponse> getMyProfile() {
        log.info("Get my profile request");
        
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.getMyProfile())
                .build();
    }

    /**
     * Update my profile
     * PUT /api/profiles/me
     */
    @PutMapping("/me")
    public ApiResponse<ProfileResponse> updateMyProfile(@Valid @RequestBody UserUpdateRequest request) {
        log.info("Update profile request");
        
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.updateMyProfile(request))
                .message("Profile updated successfully")
                .build();
    }

    /**
     * Update online visibility (show/hide online status)
     * PUT /api/profiles/me/online-visibility
     */
    @PutMapping("/me/online-visibility")
    public ApiResponse<ProfileResponse> updateOnlineVisibility(@Valid @RequestBody OnlineVisibilityRequest request) {
        log.info("Update online visibility request");

        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.updateOnlineVisibility(request))
                .message("Online visibility updated successfully")
                .build();
    }

    /**
     * Update profile privacy (public/private)
     * PUT /api/profiles/me/privacy
     */
    @PutMapping("/me/privacy")
    public ApiResponse<ProfileResponse> updatePrivacy(@Valid @RequestBody ProfilePrivacyRequest request) {
        log.info("Update privacy request");
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.updatePrivacy(request))
                .message("Privacy updated successfully")
                .build();
    }

    /**
     * Update avatar
     * PUT /api/profiles/me/avatar
     */
    @PutMapping("/me/avatar")
    public ApiResponse<ProfileResponse> updateAvatar(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("Update avatar request");
        
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.updateAvatar(file))
                .message("Avatar updated successfully")
                .build();
    }

    /**
     * Update cover photo
     * PUT /api/profiles/me/cover-photo
     */
    @PutMapping("/me/cover-photo")
    public ApiResponse<ProfileResponse> updateCoverPhoto(@RequestParam("file") MultipartFile file) throws IOException {
        log.info("Update cover photo request");
        
        return ApiResponse.<ProfileResponse>builder()
                .result(profileService.updateCoverPhoto(file))
                .message("Cover photo updated successfully")
                .build();
    }
}

