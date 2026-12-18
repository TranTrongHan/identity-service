package com.luketran.identity.repository;

import com.luketran.identity.entity.AppGoogleState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AppGoogleStateRepository extends JpaRepository<AppGoogleState, UUID> {

    Optional<AppGoogleState> findByAppIdAndStateAndDeletedAtIsNull(UUID appId, UUID state);
}
