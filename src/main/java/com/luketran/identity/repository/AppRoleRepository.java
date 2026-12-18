package com.luketran.identity.repository;

import com.luketran.identity.entity.AppRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppRoleRepository extends JpaRepository<AppRole, UUID> {

    Optional<AppRole> findByIdAndDeletedAtIsNull(UUID id);
    Optional<AppRole> findByCodeAndAppIdAndDeletedAtIsNull(String code, UUID appId);
    List<AppRole> findAllByDeletedAtIsNull();
}
