package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.NewsfeedService;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.mapper.PostMapper;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class NewsfeedServiceImpl implements NewsfeedService {

    private final PostRepository postRepository;
    private final FollowRepository followRepository;
    private final PostMapper postMapper;

    public PageResponse<PostResponse> getNewsfeed(int page, int size) {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        UUID userUuid = UUID.fromString(userId);
        log.info("Getting newsfeed for user: {}, page: {}, size: {}", userId, page, size);
        // Newsfeed shows posts from users I follow (ACCEPTED) + myself
        List<UUID> followedUserIds = followRepository.findFollowedUserIdsByFollowerIdAndStatus(
                userUuid, FollowStatus.ACCEPTED);
        log.debug("User {} follows {} users", userId, followedUserIds.size());
        // Create list of user IDs (current user + friends)
        List<UUID> userIds = new ArrayList<>(followedUserIds);
        userIds.add(userUuid);
        // Frontend sends 0-indexed pages, Spring Data expects 0-indexed
        Pageable pageable = PageRequest.of(page, size);
        Page<Post> postPage;
        
        if (userIds.size() > 1) {
            postPage = postRepository.findByAuthorIdInOrderByCreatedAtDesc(userIds, pageable);
        } else {
            postPage = postRepository.findByAuthorIdOrderByCreatedAtDesc(userUuid, pageable);
        }

        log.debug("Found {} posts for newsfeed", postPage.getTotalElements());

        return PageResponse.<PostResponse>builder()
                .currentPage(page)
                .pageSize(size)
                .totalPages(postPage.getTotalPages())
                .totalElements(postPage.getTotalElements())
                .data(postMapper.toPostResponses(postPage.getContent(), userUuid))
                .build();
    }
}



