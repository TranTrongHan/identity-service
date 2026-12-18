package com.luketran.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "account_logout")
@Getter
@Setter
public class AccountLogout extends BaseJpaEntity {

    @Column(name = "account_id", nullable = false, updatable = false)
    private UUID accountId;
}
