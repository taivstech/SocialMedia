package com.taivs.socialmedia.mapper;

import com.taivs.socialmedia.dtos.request.RoleRequest;
import com.taivs.socialmedia.dtos.response.RoleResponse;
import com.taivs.socialmedia.models.Role;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.stream.Collectors;

@Component
public class RoleMapper {

    private final PermissionMapper permissionMapper;

    public RoleMapper(PermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    /**
     * Map RoleRequest -> Role (permissions will be set in RoleService)
     */
    public Role toRole(RoleRequest request) {
        if (request == null) return null;
        Role role = new Role();
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        // role.setPermissions(...) intentionally ignored here
        return role;
    }

    public RoleResponse toRoleResponse(Role role) {
        if (role == null) return null;
        return RoleResponse.builder()
                .name(role.getName())
                .description(role.getDescription())
                .permissions(role.getPermissions() == null
                        ? Collections.emptySet()
                        : role.getPermissions().stream()
                        .map(permissionMapper::toPermissionResponse)
                        .collect(Collectors.toSet()))
                .build();
    }
}

