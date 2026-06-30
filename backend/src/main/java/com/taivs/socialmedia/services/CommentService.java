package com.taivs.socialmedia.services;

import com.taivs.socialmedia.dtos.request.CommentRequest;
import com.taivs.socialmedia.dtos.response.CommentResponse;
import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.models.Comment;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.models.User;
import com.taivs.socialmedia.exception.AppException;
import com.taivs.socialmedia.exception.ErrorCode;
import com.taivs.socialmedia.repositories.CommentRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import com.taivs.socialmedia.repositories.UserRepository;
import com.taivs.socialmedia.utils.DateTimeFormatter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.UUID;

public interface CommentService {
    public CommentResponse createComment(CommentRequest request);
    public CommentResponse updateComment(UUID commentId, CommentRequest request);
    public void deleteComment(UUID commentId);
    public PageResponse<CommentResponse> getComments(UUID postId, int page, int size);
    public PageResponse<CommentResponse> getReplies(UUID commentId, int page, int size);
    public CommentResponse getComment(UUID commentId);
}
