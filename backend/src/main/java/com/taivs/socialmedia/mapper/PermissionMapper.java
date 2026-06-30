package com.taivs.socialmedia.mapper;

import com.taivs.socialmedia.dtos.request.PermissionRequest;
import com.taivs.socialmedia.dtos.response.PermissionResponse;
import com.taivs.socialmedia.models.Permission;
import org.springframework.stereotype.Component;

@Component
public class PermissionMapper {

    public Permission toPermission(PermissionRequest request) {
        if (request == null) return null;
        Permission p = new Permission();
        p.setName(request.getName());
        p.setDescription(request.getDescription());
        return p;
    }

    public PermissionResponse toPermissionResponse(Permission permission) {
        if (permission == null) return null;
        return PermissionResponse.builder()
                .name(permission.getName())
                .description(permission.getDescription())
                .build();
    }
}

