package com.taivs.socialmedia.mapper;

import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.repositories.LikeRepository;
import com.taivs.socialmedia.utils.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Mapper để convert Post entity sang PostResponse
 */
@Component
@RequiredArgsConstructor
public class PostMapper {

    private final LikeRepository likeRepository;
    private final DateTimeFormatter dateTimeFormatter;

    /**
     * Map a list of posts, using a single batch query for like-check (eliminates N+1).
     */
    public List<PostResponse> toPostResponses(List<Post> posts, UUID currentUserId) {
        if (posts.isEmpty()) return Collections.emptyList();

        List<UUID> postIds = posts.stream().map(Post::getId).collect(Collectors.toList());
        Set<UUID> likedPostIds = likeRepository.findLikedPostIdsByUserIdAndPostIds(currentUserId, postIds);

        return posts.stream()
                .map(post -> toPostResponse(post, currentUserId, likedPostIds))
                .collect(Collectors.toList());
    }

    /**
     * Map Post entity to PostResponse (single post, queries DB for like-check)
     */
    public PostResponse toPostResponse(Post post, UUID currentUserId) {
        boolean isLiked = likeRepository.existsByPostIdAndUserId(post.getId(), currentUserId);
        return buildPostResponse(post, currentUserId, isLiked);
    }

    /**
     * Map Post entity to PostResponse with pre-loaded liked post IDs (batch-optimized)
     */
    public PostResponse toPostResponse(Post post, UUID currentUserId, Set<UUID> likedPostIds) {
        boolean isLiked = likedPostIds.contains(post.getId());
        return buildPostResponse(post, currentUserId, isLiked);
    }

    private PostResponse buildPostResponse(Post post, UUID currentUserId, boolean isLiked) {
        User author = post.getAuthor();
        boolean isOwner = author.getId().equals(currentUserId);

        List<String> imageUrls = post.getFiles().stream()
                .filter(f -> f.getContentType() != null && f.getContentType().startsWith("image/"))
                .map(f -> f.getStoragePath() != null ? f.getStoragePath() : "") // Or use a helper
                .toList();

        List<String> videoUrls = post.getFiles().stream()
                .filter(f -> f.getContentType() != null && f.getContentType().startsWith("video/"))
                .map(f -> f.getStoragePath() != null ? f.getStoragePath() : "")
                .toList();

        return PostResponse.builder()
                .id(post.getId())
                .authorId(author.getId())
                .authorUsername(author.getUsername())
                .authorAvatar(author.getProfilePicture())
                .authorName(author.getFullName())
                .content(post.getContent())
                .imageUrls(imageUrls)
                .videoUrls(videoUrls)
                .postType(post.getPostType())
                .likesCount(post.getLikesCount())
                .commentsCount(post.getCommentsCount())
                .visibility(post.getVisibility() != null ? post.getVisibility().name() : null)
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .timeAgo(dateTimeFormatter.format(post.getCreatedAt()))
                .isLiked(isLiked)
                .isOwner(isOwner)
                .build();
    }

    /**
     * Build full name từ User
     */
}
