package com.taivs.socialmedia.models;

import com.taivs.socialmedia.models.keyId.RolePermissionId;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "role_permission")
@IdClass(RolePermissionId.class)
@Getter
@Setter
public class RolePermission {

    @Id
    @Column(name = "role_name")
    private String roleName;

    @Id
    @Column(name = "permission_name")
    private String permissionName;
}

