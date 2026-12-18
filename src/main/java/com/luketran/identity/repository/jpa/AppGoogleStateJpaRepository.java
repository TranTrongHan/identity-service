package com.luketran.identity.repository.jpa;

import com.luketran.identity.entity.jpa.AppGoogleStateJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AppGoogleStateJpaRepository extends JpaRepository<AppGoogleStateJpaEntity, UUID> {

    Optional<AppGoogleStateJpaEntity> findByAppIdAndState(UUID appId, UUID state);
}
