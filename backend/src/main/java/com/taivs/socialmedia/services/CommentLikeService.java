package com.taivs.socialmedia.services;

import com.taivs.socialmedia.models.Comment;
import com.taivs.socialmedia.models.CommentLike;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.CommentLikeRepository;
import com.taivs.socialmedia.repositories.CommentRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.UUID;

public interface CommentLikeService {
    public void likeComment(UUID commentId);
    public void unlikeComment(UUID commentId);
}
