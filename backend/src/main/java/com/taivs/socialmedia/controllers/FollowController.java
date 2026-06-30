package com.taivs.socialmedia.controllers;

import com.taivs.socialmedia.dtos.request.SendFollowRequestRequest;
import com.taivs.socialmedia.dtos.response.ApiResponse;
import com.taivs.socialmedia.dtos.response.FollowRequestResponse;
import com.taivs.socialmedia.dtos.response.FollowUserResponse;
import com.taivs.socialmedia.services.FollowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/follows")
@RequiredArgsConstructor
@Slf4j
public class FollowController {

    private final FollowService followService;

    @PostMapping("/requests")
    public ApiResponse<Void> sendFollowRequest(@Valid @RequestBody SendFollowRequestRequest request) {
        followService.sendFollowRequest(request);
        return ApiResponse.<Void>builder().message("Follow request sent successfully").build();
    }

    @PostMapping("/requests/{followerUserId}/accept")
    public ApiResponse<Void> acceptFollowRequest(@PathVariable UUID followerUserId) {
        followService.acceptFollowRequest(followerUserId);
        return ApiResponse.<Void>builder().message("Follow request accepted").build();
    }

    @PostMapping("/requests/{followerUserId}/reject")
    public ApiResponse<Void> rejectFollowRequest(@PathVariable UUID followerUserId) {
        followService.rejectFollowRequest(followerUserId);
        return ApiResponse.<Void>builder().message("Follow request rejected").build();
    }

    @DeleteMapping("/requests/{followedUserId}")
    public ApiResponse<Void> cancelFollowRequest(@PathVariable UUID followedUserId) {
        followService.cancelFollowRequest(followedUserId);
        return ApiResponse.<Void>builder().message("Follow request canceled").build();
    }

    @DeleteMapping("/{followedUserId}")
    public ApiResponse<Void> unfollow(@PathVariable UUID followedUserId) {
        followService.unfollow(followedUserId);
        return ApiResponse.<Void>builder().message("Unfollowed successfully").build();
    }

    @GetMapping("/following")
    public ApiResponse<List<FollowUserResponse>> getMyFollowing() {
        return ApiResponse.<List<FollowUserResponse>>builder()
                .result(followService.getMyFollowing())
                .build();
    }

    @GetMapping("/followers")
    public ApiResponse<List<FollowUserResponse>> getMyFollowers() {
        return ApiResponse.<List<FollowUserResponse>>builder()
                .result(followService.getMyFollowers())
                .build();
    }

    /**
     * Remove a follower (kick them out from my followers list)
     * DELETE /api/follows/followers/{followerUserId}
     */
    @DeleteMapping("/followers/{followerUserId}")
    public ApiResponse<Void> removeFollower(@PathVariable UUID followerUserId) {
        followService.removeFollower(followerUserId);
        return ApiResponse.<Void>builder().message("Follower removed successfully").build();
    }

    @GetMapping("/requests/sent")
    public ApiResponse<List<FollowRequestResponse>> getSentRequests() {
        return ApiResponse.<List<FollowRequestResponse>>builder()
                .result(followService.getSentRequests())
                .build();
    }

    @GetMapping("/requests/received")
    public ApiResponse<List<FollowRequestResponse>> getReceivedRequests() {
        return ApiResponse.<List<FollowRequestResponse>>builder()
                .result(followService.getReceivedRequests())
                .build();
    }
}

