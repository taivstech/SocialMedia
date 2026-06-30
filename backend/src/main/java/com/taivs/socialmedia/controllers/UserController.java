package com.taivs.socialmedia.controllers;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.taivs.socialmedia.dtos.request.ChangePasswordRequest;
import com.taivs.socialmedia.dtos.request.SetPasswordRequest;
import com.taivs.socialmedia.dtos.request.ChangeEmailRequest;
import com.taivs.socialmedia.dtos.request.UserCreationRequest;
import com.taivs.socialmedia.dtos.request.UserUpdateRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.UserResponse;
import com.taivs.socialmedia.services.UserService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {
    private final UserService userService;

    @PostMapping("/registration")
    ApiResponse<UserResponse> createUser(@RequestBody @Valid UserCreationRequest request) {
        log.info("Creating user with username: {}", request.getUsername());
        return ApiResponse.<UserResponse>builder()
                .code(201)
                .message("User created successfully")
                .result(userService.createUser(request))
                .build();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<List<UserResponse>> getUsers() {
        return ApiResponse.<List<UserResponse>>builder()
                .result(userService.getUsers())
                .build();
    }

    @GetMapping("/{userId}")
    ApiResponse<UserResponse> getUser(@PathVariable("userId") UUID userId) {
        return ApiResponse.<UserResponse>builder()
                .result(userService.getUser(userId))
                .build();
    }

    @GetMapping("/my-info")
    ApiResponse<UserResponse> getMyInfo() {
        return ApiResponse.<UserResponse>builder()
                .result(userService.getMyInfo())
                .build();
    }

    @PutMapping("/change-password")
    ApiResponse<Void> changePassword(@RequestBody @Valid ChangePasswordRequest request) {
        log.info("Change password request received");
        userService.changePassword(request);
        return ApiResponse.<Void>builder()
                .message("Password changed successfully")
                .build();
    }

    @PutMapping("/set-password")
    ApiResponse<Void> setPassword(@RequestBody @Valid SetPasswordRequest request) {
        log.info("Set password request received (OAuth2 user)");
        userService.setPassword(request);
        return ApiResponse.<Void>builder()
                .message("Password set successfully. You can now login with username/password")
                .build();
    }

    @PutMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<UserResponse> updateUser(
            @PathVariable UUID userId,
            @RequestBody @Valid UserUpdateRequest request) {
        log.info("Update user request received for userId: {}", userId);
        return ApiResponse.<UserResponse>builder()
                .result(userService.updateUser(userId, request))
                .build();
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<Void> deleteUser(@PathVariable UUID userId) {
        log.info("Delete user request received for userId: {}", userId);
        userService.deleteUser(userId);
        return ApiResponse.<Void>builder()
                .message("User deleted successfully")
                .build();
    }

    @GetMapping("/username/{username}")
    ApiResponse<UserResponse> getUserByUsername(@PathVariable String username) {
        log.info("Get user by username: {}", username);
        return ApiResponse.<UserResponse>builder()
                .result(userService.findByUserName(username))
                .build();
    }

    // ============================================================================
    // EMAIL CHANGE ENDPOINT (Separate from Profile Update)
    // ============================================================================

    @PutMapping("/change-email")
    ApiResponse<UserResponse> changeEmail(@RequestBody @Valid ChangeEmailRequest request) {
        log.info("Change email request received for user");
        return ApiResponse.<UserResponse>builder()
                .message("Email changed successfully")
                .result(userService.changeEmail(request))
                .build();
    }
}

