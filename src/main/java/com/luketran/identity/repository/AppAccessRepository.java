package com.luketran.identity.repository;

import com.luketran.identity.entity.AppAccess;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppAccessRepository extends JpaRepository<AppAccess, UUID> {

    Optional<AppAccess> findByIdAndDeletedAtIsNull(UUID id);
    Optional<AppAccess> findByAccountIdAndAppIdAndDeletedAtIsNull(UUID accountId, UUID appId);

    List<AppAccess> findAllByAppIdAndDeletedAtIsNull(UUID appId);

    @EntityGraph(attributePaths = {"app", "role"})
    List<AppAccess> findAllByAccountIdAndDeletedAtIsNullAndAppDeletedAtIsNull(UUID accountId);
}
