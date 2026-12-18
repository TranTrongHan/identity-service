package com.luketran.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hantran.boot.data.entity.BaseEntity;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "reset_password_request")
public class ResetPasswordRequest extends BaseEntity {

    @Column(name = "app_id", nullable = false)
    private UUID appId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "expired_at", nullable = false)
    private Instant expiredAt;
}
