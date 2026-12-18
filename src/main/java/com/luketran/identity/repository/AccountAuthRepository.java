package com.luketran.identity.repository;

import com.luketran.identity.entity.AccountAuth;
import com.luketran.identity.enums.AuthFieldType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountAuthRepository extends BaseRepository<AccountAuth> {

    Optional<AccountAuth> findByFieldTypeAndFieldValue(AuthFieldType fieldType, String fieldValue);

    Optional<AccountAuth> findWithAccount(AuthFieldType fieldType, String fieldValue);

    List<AccountAuth> findAllByAccountId(UUID accountId);

    AccountAuth save(AccountAuth accountAuth);

    void deleteById(UUID id);
}
