package com.luketran.identity.repository.jpa;

import com.luketran.identity.entity.jpa.AppAccessJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppAccessJpaRepository extends JpaRepository<AppAccessJpaEntity, UUID> {
    Optional<AppAccessJpaEntity> findByAccountIdAndAppIdAndDeletedAtIsNull(UUID accountId, UUID appId);

    List<AppAccessJpaEntity> findAllByAppIdAndDeletedAtIsNull(UUID appId);
}
