package com.luketran.identity.repository;

import com.luketran.identity.entity.AppPermission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppPermissionRepository extends JpaRepository<AppPermission, UUID> {

    Optional<AppPermission> findByIdAndDeletedAtIsNull(UUID id);
    List<AppPermission> findAllByAppIdAndDeletedAtIsNull(UUID appId);
}
