package com.taivs.socialmedia.services;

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
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public interface UserService {
    public UserResponse createUser(UserCreationRequest request);
    public UserResponse getMyInfo();
    public List<UserResponse> getUsers();
    public UserResponse getUser(UUID id);
    public UserResponse findByUserName(String userName);
    public UserResponse updateUser(UUID userId, UserUpdateRequest request);
    public void deleteUser(UUID userId);
    public void changePassword(ChangePasswordRequest request);
    public void setPassword(SetPasswordRequest request);
    public UserResponse changeEmail(ChangeEmailRequest request);
}
