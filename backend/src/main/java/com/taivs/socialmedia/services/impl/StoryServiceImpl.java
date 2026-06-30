package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.StoryService;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StoryServiceImpl implements StoryService {

    private final StoryRepository storyRepository;
    private final UserRepository userRepository;
    private final FileEntityRepository fileEntityRepository;
    private final FileService fileService;
    private final FollowRepository followRepository;

    @Transactional
    public StoryResponse createStory(StoryCreationRequest request) {
        UUID userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        // Create FileEntity from ImageKit (using similar logic as PostService)
        FileEntity fileEntity = createFileEntityFromImageKit(request.getFileId(), user);

        Story story = Story.builder()
                .user(user)
                .file(fileEntity)
                .visibility(request.getVisibility())
                .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
                .build();

        story = storyRepository.save(story);
        
        // Mark file as used (prevent orphan cleanup)
        fileEntity.setIsUsed(true);
        fileEntityRepository.save(fileEntity);
        
        log.info("Story created: {}", story.getId());

        return mapToResponse(story, userId);
    }

    /**
     * Create a TEXT story by generating an inline SVG data URI.
     * This avoids requiring a multipart 'file' upload and keeps DB schema unchanged.
     */
    @Transactional
    public StoryResponse createTextStory(StoryTextCreationRequest request) {
        UUID userId = getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_EXISTED));

        String bg = request.getBackground();
        if (bg == null || bg.isBlank()) bg = "#4f46e5";

        String safeText = request.getText() == null ? "" : request.getText().trim();
        if (safeText.isBlank()) {
            throw new AppException(ErrorCode.INVALID_REQUEST, "Text is required");
        }

        String svg = buildTextStorySvg(safeText, bg);
        String dataUri = "data:image/svg+xml;base64," + Base64.getEncoder().encodeToString(svg.getBytes());

        FileEntity fileEntity = FileEntity.builder()
                .filename("inline-story-" + UUID.randomUUID())
                .originalFilename("story-text.svg")
                .contentType("image/svg+xml")
                .sizeBytes((long) svg.getBytes().length)
                .storagePath(dataUri)
                .storageProvider("INLINE")
                .md5Hash(null)
                .isPublic(true)
                .isUsed(true)
                .owner(user)
                .createdAt(Instant.now())
                .build();

        fileEntity = fileEntityRepository.save(fileEntity);

        Story story = Story.builder()
                .user(user)
                .file(fileEntity)
                .visibility(request.getVisibility())
                .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
                .build();

        story = storyRepository.save(story);
        log.info("Text story created: {}", story.getId());
        return mapToResponse(story, userId);
    }

    public List<StoryResponse> getActiveStories() {
        UUID userId = getCurrentUserId();
        return storyRepository.findActiveStoriesForFeed(userId, Instant.now())
                .stream()
                .map(s -> mapToResponse(s, userId))
                .collect(Collectors.toList());
    }

    public StoryResponse getStoryById(UUID storyId) {
        UUID viewerId = getCurrentUserId();
        Story story = storyRepository.findById(storyId)
                .orElseThrow(() -> new AppException(ErrorCode.STORY_NOT_FOUND));

        if (story.getExpiresAt() != null && story.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(ErrorCode.STORY_NOT_FOUND);
        }

        User author = story.getUser();
        if (!canViewByAccountPrivacy(viewerId, author)) {
            // As requested: ONLY account privacy controls access (public/private)
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }

        return mapToResponse(story, viewerId);
    }

    @Scheduled(cron = "0 0 * * * *") // Every hour
    @Transactional
    public void cleanupExpiredStories() {
        log.info("Starting expired stories cleanup...");
        List<Story> expiredStories = storyRepository.findByExpiresAtBefore(Instant.now());

        for (Story story : expiredStories) {
            try {
                // Delete from ImageKit only if stored there
                if (story.getFile() != null && "IMAGEKIT".equalsIgnoreCase(story.getFile().getStorageProvider())) {
                    String fileId = story.getFile().getFilename(); // ImageKit fileId
                    fileService.deleteFile(fileId);
                }

                // Delete story (cascades to FileEntity due to CascadeType.ALL)
                storyRepository.delete(story);
                log.info("Deleted expired story: {}", story.getId());
            } catch (Exception e) {
                log.error("Failed to delete expired story: {}", story.getId(), e);
            }
        }
    }

    private String buildTextStorySvg(String text, String background) {
        // Very simple SVG generator; FE can still treat it as an image story.
        // Escape basic XML entities
        String escaped = text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");

        // Wrap long text a bit by inserting line breaks every ~28 chars (rough)
        StringBuilder lines = new StringBuilder();
        int max = 28;
        for (int i = 0; i < escaped.length(); i += max) {
            int end = Math.min(i + max, escaped.length());
            lines.append(escaped, i, end);
            if (end < escaped.length()) lines.append("\n");
        }

        String[] split = lines.toString().split("\n");

        StringBuilder tspans = new StringBuilder();
        int startY = 220;
        int lineHeight = 52;
        for (int i = 0; i < split.length; i++) {
            int y = startY + (i * lineHeight);
            tspans.append("<tspan x='50%' y='").append(y).append("'>")
                    .append(split[i]).append("</tspan>");
        }

        return "<svg xmlns='http://www.w3.org/2000/svg' width='512' height='512'>"
                + "<rect width='512' height='512' fill='" + background + "'/>"
                + "<text x='50%' y='50%' text-anchor='middle' dominant-baseline='middle' "
                + "font-family='Arial' font-size='44' fill='white'>"
                + tspans
                + "</text>"
                + "</svg>";
    }

    private FileEntity createFileEntityFromImageKit(String fileIdOrUuid, User owner) {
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

        return fileEntity;
    }

    private StoryResponse mapToResponse(Story story, UUID currentUserId) {
        return StoryResponse.builder()
                .id(story.getId())
                .userId(story.getUser().getId())
                .username(story.getUser().getUsername())
                .userAvatar(story.getUser().getProfilePicture())
                .fileUrl(story.getFile().getStoragePath())
                .contentType(story.getFile().getContentType())
                .createdAt(story.getCreatedAt())
                .expiresAt(story.getExpiresAt())
                .visibility(story.getVisibility())
                .isOwner(story.getUser().getId().equals(currentUserId))
                .build();
    }

    private UUID getCurrentUserId() {
        String userId = SecurityContextHolder.getContext().getAuthentication().getName();
        return UUID.fromString(userId);
    }

    private boolean canViewByAccountPrivacy(UUID viewerId, User author) {
        if (author == null) return false;
        UUID authorId = author.getId();
        if (authorId != null && authorId.equals(viewerId)) return true;

        boolean isPrivate = Boolean.TRUE.equals(author.getIsPrivate());
        if (!isPrivate) return true; // public account -> viewable

        // private account -> only followers can view
        return followRepository.existsByFollowerIdAndFollowedUserIdAndStatus(viewerId, authorId, FollowStatus.ACCEPTED);
    }
}


