package com.taivs.socialmedia.services;

import java.util.List;
import com.taivs.socialmedia.dtos.request.PermissionRequest;
import com.taivs.socialmedia.dtos.response.PermissionResponse;
import com.taivs.socialmedia.models.Permission;
import com.taivs.socialmedia.mapper.PermissionMapper;
import com.taivs.socialmedia.repositories.PermissionRepository;

public interface PermissionService {
    public PermissionResponse create(PermissionRequest request);
    public List<PermissionResponse> getAll();
    public void delete(String permission);
}
