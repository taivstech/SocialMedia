package com.taivs.socialmedia.services;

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
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

public interface ProfileService {
    public ProfileResponse getProfile(UUID userId);
    public ProfileResponse getProfileByUsername(String username);
    public List<ProfileResponse> searchProfiles(String keyword);
    public List<ProfileResponse> getAllProfiles();
    public ProfileResponse getMyProfile();
    public ProfileResponse updateMyProfile(UserUpdateRequest request);
    public ProfileResponse updateAvatar(MultipartFile file) throws IOException;
    public ProfileResponse updateCoverPhoto(MultipartFile file) throws IOException;
    public ProfileResponse updatePrivacy(ProfilePrivacyRequest request);
    public ProfileResponse updateOnlineVisibility(OnlineVisibilityRequest request);
}
