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
@Table(name = "app_google_state")
public class AppGoogleState extends BaseEntity {

    @Column(name = "app_id", nullable = false)
    private UUID appId;

    @Column(name = "state", nullable = false)
    private UUID state;

    @Column(name = "redirect_uri", nullable = false)
    private String redirectUri;

    @Column(name = "expired_at", nullable = false)
    private Instant expiredAt;
}
