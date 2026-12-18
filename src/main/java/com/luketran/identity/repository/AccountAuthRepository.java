package com.luketran.identity.repository;

import com.luketran.identity.entity.AccountAuth;
import com.luketran.identity.enums.AuthFieldType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountAuthRepository extends JpaRepository<AccountAuth, UUID> {
    Optional<AccountAuth> findByFieldTypeAndFieldValueAndDeletedAtIsNull(AuthFieldType fieldType, String fieldValue);

    List<AccountAuth> findAllByAccountIdAndDeletedAtIsNull(UUID accountId);
}
