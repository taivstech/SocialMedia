package com.taivs.socialmedia.services;

import com.taivs.socialmedia.dtos.request.StoryCreationRequest;
import com.taivs.socialmedia.dtos.request.StoryTextCreationRequest;
import com.taivs.socialmedia.dtos.response.StoryResponse;
import com.taivs.socialmedia.models.FileEntity;
import com.taivs.socialmedia.models.Story;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.FileEntityRepository;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.StoryRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public interface StoryService {
    public StoryResponse createStory(StoryCreationRequest request);
    public StoryResponse createTextStory(StoryTextCreationRequest request);
    public List<StoryResponse> getActiveStories();
    public StoryResponse getStoryById(UUID storyId);
    public void cleanupExpiredStories();
}
