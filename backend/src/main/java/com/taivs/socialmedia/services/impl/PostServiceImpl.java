package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.PostService;
import com.taivs.socialmedia.dtos.request.PostCreationRequest;
import com.taivs.socialmedia.dtos.request.PostUpdateRequest;
import com.taivs.socialmedia.repositories.FileEntityRepository;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.enums.VisibilityPost;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.mapper.PostMapper;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.repositories.HashtagPopularityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.UUID;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.taivs.socialmedia.models.FileEntity;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private final NotificationService notificationService;
    private final PostMapper postMapper;
    private final FileService fileService;
    private final FileEntityRepository fileEntityRepository;
    private final HashtagPopularityRepository hashtagPopularityRepository;
    private final EngagementTrackingService engagementTrackingService;
    @Qualifier("taskExecutor")
    private final TaskExecutor taskExecutor;

    @Transactional
    public PostResponse createPost(PostCreationRequest request) {
        UUID userId = getCurrentUserId();

        if ((request.getContent() == null || request.getContent().trim().isEmpty())
                && (request.getImageFileIds() == null || request.getImageFileIds().isEmpty())
                && (request.getVideoFileIds() == null || request.getVideoFileIds().isEmpty())) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }

        User author = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        VisibilityPost visibility = request.getVisibility() != null ? request.getVisibility() : VisibilityPost.PUBLIC;

        List<FileEntity> files = new ArrayList<>();

        // Process Image Files
        if (request.getImageFileIds() != null) {
            for (String fileId : request.getImageFileIds()) {
                files.add(createFileEntityFromImageKit(fileId, author, "image/"));
            }
        }

        // Process Video Files
        if (request.getVideoFileIds() != null) {
            for (String fileId : request.getVideoFileIds()) {
                files.add(createFileEntityFromImageKit(fileId, author, "video/"));
            }
        }

        Post post = Post.builder()
                .author(author)
                .content(request.getContent())
                .visibility(visibility)
                .likesCount(0)
                .commentsCount(0)
                .files(files)
                .build();

        post = postRepository.save(post);

        // Extract and track hashtags from post content
        extractAndTrackHashtags(post.getContent());

        // Mark files as used (prevent orphan cleanup)
        for (FileEntity file : files) {
            file.setIsUsed(true);
            fileEntityRepository.save(file);
        }

        // Fan-out notifications to followers asynchronously after the DB transaction commits.
        // This keeps the HTTP response fast regardless of follower count.
        final Post savedPost = post;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                taskExecutor.execute(() -> notifyFollowersAboutNewPost(author, savedPost));
            }
        });

        return postMapper.toPostResponse(post, userId);
    }

    private FileEntity createFileEntityFromImageKit(String fileIdOrUuid, User owner, String expectedTypePrefix) {
        // Accept BOTH:
        // - FileEntity.id (UUID returned by /files/upload)
        // - ImageKit fileId (stored in FileEntity.filename)
        FileEntity fileEntity = fileService.resolveFileEntity(fileIdOrUuid);

        // Validate ownership
        if (!fileEntity.getOwner().getId().equals(owner.getId())) {
            log.error("File ownership mismatch: fileId={}, ownerId={}, requesterId={}",
                    fileIdOrUuid, fileEntity.getOwner().getId(), owner.getId());
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        // Validate content type prefix if specified
        if (expectedTypePrefix != null && !fileEntity.getContentType().startsWith(expectedTypePrefix)) {
            log.error("File type mismatch: fileId={}, contentType={}, expected={}",
                    fileIdOrUuid, fileEntity.getContentType(), expectedTypePrefix);
            throw new AppException(ErrorCode.INVALID_REQUEST, "Invalid file type");
        }

        return fileEntity;
    }

    @Transactional
    public PostResponse updatePost(UUID postId, PostUpdateRequest request) {
        UUID userId = getCurrentUserId();

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        if (!post.getAuthor().getId().equals(userId)) {
            throw new AppException(ErrorCode.POST_NOT_OWNED);
        }

        // Update content
        if (request.getContent() != null) {
            post.setContent(request.getContent());
        }

        // Update visibility
        if (request.getVisibility() != null) {
            post.setVisibility(request.getVisibility());
        }

        // Remove files if requested
        if (request.getRemoveFileIds() != null && !request.getRemoveFileIds().isEmpty()) {
            List<FileEntity> filesToRemove = post.getFiles().stream()
                    .filter(f -> request.getRemoveFileIds().contains(f.getId()))
                    .collect(java.util.stream.Collectors.toList());
            
            for (FileEntity file : filesToRemove) {
                post.getFiles().remove(file);
                fileService.deleteFile(file.getFilename()); // Delete from ImageKit
                fileEntityRepository.delete(file); // Delete from DB
            }
        }

        // Add new files
        List<FileEntity> newFiles = new ArrayList<>();
        if (request.getImageFileIds() != null) {
            for (String fileId : request.getImageFileIds()) {
                FileEntity file = createFileEntityFromImageKit(fileId, post.getAuthor(), "image/");
                file.setIsUsed(true);
                fileEntityRepository.save(file);
                newFiles.add(file);
            }
        }
        if (request.getVideoFileIds() != null) {
            for (String fileId : request.getVideoFileIds()) {
                FileEntity file = createFileEntityFromImageKit(fileId, post.getAuthor(), "video/");
                file.setIsUsed(true);
                fileEntityRepository.save(file);
                newFiles.add(file);
            }
        }
        
        post.getFiles().addAll(newFiles);
        post = postRepository.save(post);

        return postMapper.toPostResponse(post, userId);
    }

    @Transactional
    public void deletePost(UUID postId) {
        UUID userId = getCurrentUserId();

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        if (!post.getAuthor().getId().equals(userId)) {
            throw new AppException(ErrorCode.POST_NOT_OWNED);
        }

        // Collect file IDs to delete AFTER successful transaction commit
        List<String> fileIdsToDelete = new ArrayList<>();
        if (post.getFiles() != null) {
            for (FileEntity file : post.getFiles()) {
                if (file.getFilename() != null && !file.getFilename().isBlank()) {
                    fileIdsToDelete.add(file.getFilename());
                }
            }
        }

        postRepository.delete(post);

        // Delete from ImageKit only after DB commit succeeds (prevents orphaned state)
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                for (String fileId : fileIdsToDelete) {
                    try {
                        fileService.deleteFile(fileId);
                    } catch (Exception e) {
                        log.error("Failed to delete file {} from storage after post deletion", fileId, e);
                    }
                }
            }
        });
    }

    public PostResponse getPost(UUID postId) {
        UUID userId = getCurrentUserId();

        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));

        // Enforce post privacy & profile privacy
        enforceCanViewPost(userId, post);

        // Track view engagement asynchronously
        taskExecutor.execute(() -> {
            try {
                engagementTrackingService.trackEngagement(userId, postId, "view");
            } catch (Exception e) {
                log.debug("Failed to track view for post {}: {}", postId, e.getMessage());
            }
        });

        return postMapper.toPostResponse(post, userId);
    }

    public PageResponse<PostResponse> getMyPosts(int page, int size) {
        UUID userId = getCurrentUserId();
        return getPostsOfUser(userId, page, size);
    }

    public PageResponse<PostResponse> getPostsOfUser(UUID authorId, int page, int size) {
        UUID currentUserId = getCurrentUserId();
        enforceCanViewAuthorContent(currentUserId, authorId);
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), size);

        Page<Post> postPage = postRepository.findVisiblePostsByAuthorId(authorId, currentUserId, pageable);

        return PageResponse.<PostResponse>builder()
                .currentPage(page)
                .pageSize(size)
                .totalPages(postPage.getTotalPages())
                .totalElements(postPage.getTotalElements())
                .data(postMapper.toPostResponses(postPage.getContent(), currentUserId))
                .build();
    }

    private void enforceCanViewPost(UUID viewerId, Post post) {
        UUID authorId = post.getAuthor().getId();
        if (viewerId != null && viewerId.equals(authorId)) {
            return;
        }

        // 1. Enforce post-level visibility
        if (post.getVisibility() == VisibilityPost.PRIVATE) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "This post is private");
        }

        if (post.getVisibility() == VisibilityPost.FRIEND) {
            boolean viewerFollowsAuthor = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    viewerId, authorId, FollowStatus.ACCEPTED);
            boolean authorFollowsViewer = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                    authorId, viewerId, FollowStatus.ACCEPTED);
            if (!viewerFollowsAuthor || !authorFollowsViewer) {
                throw new AppException(ErrorCode.UNAUTHORIZED, "Only mutual friends can view this post");
            }
        }

        // 2. Enforce profile-level privacy
        enforceCanViewAuthorContent(viewerId, authorId);
    }

    private void enforceCanViewAuthorContent(UUID viewerId, UUID authorId) {
        if (viewerId != null && viewerId.equals(authorId)) {
            return;
        }
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));
        boolean isPrivate = Boolean.TRUE.equals(author.getIsPrivate());
        if (!isPrivate) {
            return;
        }
        boolean isFollowing = followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(
                viewerId, authorId, FollowStatus.ACCEPTED);
        if (!isFollowing) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }

    private void notifyFollowersAboutNewPost(User author, Post post) {
        try {
            List<UUID> followerIds = followRepository.findFollowerIdsByFollowedUserIdAndStatus(
                    author.getId(), FollowStatus.ACCEPTED);

            if (followerIds.isEmpty()) {
                return;
            }

            for (UUID followerId : followerIds) {
                notificationService.createNotification(
                        followerId,
                        "NEW_POST",
                        "New Post",
                        author.getUsername() + " created a new post",
                        "POST",
                        post.getId(),
                        author.getId());
            }

            log.info("NEW_POST notifications sent to {} followers of authorId={}",
                    followerIds.size(), author.getId());
        } catch (Exception e) {
            log.error("Error sending post notifications for authorId={}", author.getId(), e);
        }
    }

    // determinePostType logic moved to Post entity

    private UUID getCurrentUserId() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return UUID.fromString(userId);
    }

    private static final Pattern HASHTAG_PATTERN = Pattern.compile("#(\\w+)");

    private void extractAndTrackHashtags(String content) {
        if (content == null || content.isBlank()) return;
        Matcher matcher = HASHTAG_PATTERN.matcher(content);
        while (matcher.find()) {
            String tag = matcher.group(1).toLowerCase();
            hashtagPopularityRepository.upsertHashtag(tag);
        }
    }
}


