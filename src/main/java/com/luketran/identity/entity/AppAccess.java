package com.luketran.identity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "app_access", uniqueConstraints = {
        @UniqueConstraint(name = "uq_app_access_account_app", columnNames = {"account_id", "app_id"})
})
public class AppAccess extends BaseJpaEntity {

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "app_id", nullable = false)
    private UUID appId;

    @Column(name = "role_id")
    private UUID roleId;

    @Column(name = "scope", nullable = false, columnDefinition = "TEXT DEFAULT ''")
    private String scope;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "app_id", insertable = false, updatable = false)
    private App app;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", insertable = false, updatable = false)
    private AppRole role;
}
