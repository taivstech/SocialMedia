package com.taivs.socialmedia.services;

import java.util.HashSet;
import java.util.List;
import com.taivs.socialmedia.dtos.request.RoleRequest;
import com.taivs.socialmedia.dtos.response.RoleResponse;
import com.taivs.socialmedia.mapper.RoleMapper;
import com.taivs.socialmedia.repositories.PermissionRepository;
import com.taivs.socialmedia.repositories.RoleRepository;

public interface RoleService {
    public RoleResponse create(RoleRequest request);
    public List<RoleResponse> getAll();
    public void delete(String role);
}
