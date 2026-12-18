package com.luketran.identity.repository;

import com.luketran.identity.entity.AppRolePermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AppRolePermissionRepository extends JpaRepository<AppRolePermission, UUID> {
    List<AppRolePermission> findAllByRoleIdAndDeletedAtIsNull(UUID roleId);
    void deleteAllByRoleId(UUID roleId);
}
