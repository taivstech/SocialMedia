package com.taivs.socialmedia.services.impl;



import com.taivs.socialmedia.services.*;
import com.taivs.socialmedia.services.PermissionService;
import java.util.List;

import org.springframework.stereotype.Service;

import com.taivs.socialmedia.dtos.request.PermissionRequest;
import com.taivs.socialmedia.dtos.response.PermissionResponse;
import com.taivs.socialmedia.models.Permission;
import com.taivs.socialmedia.mapper.PermissionMapper;
import com.taivs.socialmedia.repositories.PermissionRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionServiceImpl implements PermissionService {
    private final PermissionRepository permissionRepository;
    private  final PermissionMapper permissionMapper;

    public PermissionResponse create(PermissionRequest request) {
        Permission permission = permissionMapper.toPermission(request);
        permission = permissionRepository.save(permission);
        log.info("Created permission: {}", permission.getName());
        return permissionMapper.toPermissionResponse(permission);
    }

    public List<PermissionResponse> getAll() {
        var permissions = permissionRepository.findAll();
        return permissions.stream().map(permissionMapper::toPermissionResponse).toList();
    }

    public void delete(String permission) {
        permissionRepository.deleteById(permission);
        log.info("Deleted permission: {}", permission);
    }
}



