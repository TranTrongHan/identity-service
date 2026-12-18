package com.luketran.identity.repository;

import com.luketran.identity.entity.ResetPasswordRequest;

import java.util.Optional;
import java.util.UUID;

public interface ResetPasswordRequestRepository {

    Optional<ResetPasswordRequest> findById(UUID id);

    ResetPasswordRequest save(ResetPasswordRequest entity);

    void deleteById(UUID id);
}
