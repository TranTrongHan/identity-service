package com.luketran.identity.repository.jpa;


import com.luketran.identity.entity.jpa.AccountSessionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountSessionJpaRepository extends JpaRepository<AccountSessionJpaEntity, UUID> {
    AccountSessionJpaEntity findByAccountIdAndAppId(UUID accountId, UUID appId);
    void deleteAllByAccountId(UUID accountId);
}
