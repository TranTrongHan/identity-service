package com.luketran.identity.repository;

import com.luketran.identity.entity.ResetPasswordRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ResetPasswordRequestRepository extends JpaRepository<ResetPasswordRequest, UUID> {

    Optional<ResetPasswordRequest> findByIdAndDeletedAtIsNull(UUID id);
}
