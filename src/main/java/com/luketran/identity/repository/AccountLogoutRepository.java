package com.luketran.identity.repository;

import java.util.Optional;
import java.util.UUID;

import com.luketran.identity.entity.AccountLogout;

public interface AccountLogoutRepository extends BaseRepository<AccountLogout> {
    Optional<AccountLogout> findByAccountId(UUID accountId);

    void deleteByAccountId(UUID accountId);
}
