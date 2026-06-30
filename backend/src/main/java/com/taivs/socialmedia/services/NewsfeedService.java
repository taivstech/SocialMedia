package com.taivs.socialmedia.services;

import com.taivs.socialmedia.dtos.response.PageResponse;
import com.taivs.socialmedia.dtos.response.PostResponse;
import com.taivs.socialmedia.models.Post;
import com.taivs.socialmedia.enums.FollowStatus;
import com.taivs.socialmedia.mapper.PostMapper;
import com.taivs.socialmedia.repositories.FollowRepository;
import com.taivs.socialmedia.repositories.PostRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public interface NewsfeedService {
    public PageResponse<PostResponse> getNewsfeed(int page, int size);
}
