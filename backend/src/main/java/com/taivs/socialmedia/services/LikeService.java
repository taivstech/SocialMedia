package com.taivs.socialmedia.services;

import com.taivs.socialmedia.models.Like;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.LikeRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Instant;
import java.util.UUID;

public interface LikeService {
    public void likePost(UUID postId);
    public void unlikePost(UUID postId);
    public boolean isLikedByUser(UUID postId, UUID userId);
    public long getLikeCount(UUID postId);
}
