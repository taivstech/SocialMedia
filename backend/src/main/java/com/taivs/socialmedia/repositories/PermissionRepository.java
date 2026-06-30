package com.taivs.socialmedia.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.taivs.socialmedia.models.Permission;

@Repository
public interface PermissionRepository extends JpaRepository<Permission, String> {}

