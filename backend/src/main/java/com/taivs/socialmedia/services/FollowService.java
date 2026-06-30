package com.taivs.socialmedia.services;

import com.taivs.socialmedia.dtos.request.SendFollowRequestRequest;
import com.taivs.socialmedia.dtos.response.FollowRequestResponse;
import com.taivs.socialmedia.dtos.response.FollowUserResponse;
import com.taivs.socialmedia.models.Follow;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public interface FollowService {
    public void sendFollowRequest(SendFollowRequestRequest request);
    public void acceptFollowRequest(UUID followerUserId);
    public void rejectFollowRequest(UUID followerUserId);
    public void cancelFollowRequest(UUID followedUserId);
    public void unfollow(UUID followedUserId);
    public void removeFollower(UUID followerUserId);
    public List<FollowUserResponse> getMyFollowing();
    public List<FollowUserResponse> getMyFollowers();
    public List<FollowRequestResponse> getSentRequests();
    public List<FollowRequestResponse> getReceivedRequests();
}
