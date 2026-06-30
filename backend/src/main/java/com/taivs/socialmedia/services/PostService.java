package com.taivs.socialmedia.services;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;
import com.taivs.socialmedia.models.FileEntity;

public interface PostService {
    public PostResponse createPost(PostCreationRequest request);
    public PostResponse updatePost(UUID postId, PostUpdateRequest request);
    public void deletePost(UUID postId);
    public PostResponse getPost(UUID postId);
    public PageResponse<PostResponse> getMyPosts(int page, int size);
    public PageResponse<PostResponse> getPostsOfUser(UUID authorId, int page, int size);
}
