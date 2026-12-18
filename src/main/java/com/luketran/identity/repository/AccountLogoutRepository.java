package com.luketran.identity.repository;

import com.luketran.identity.entity.AccountLogout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface AccountLogoutRepository extends JpaRepository<AccountLogout, UUID> {

    Optional<AccountLogout> findByAccountIdAndDeletedAtIsNull(UUID accountId);

    @Transactional
    void deleteByAccountId(UUID accountId);
}
