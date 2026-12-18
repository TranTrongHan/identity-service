package com.luketran.identity.repository.jpa;

import com.luketran.identity.entity.jpa.ResetPasswordRequestJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ResetPasswordRequestJpaRepository extends JpaRepository<ResetPasswordRequestJpaEntity, UUID> {
}
