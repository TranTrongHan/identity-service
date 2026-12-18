package com.luketran.identity.repository.jpa;


import com.luketran.identity.enums.AuthFieldType;
import com.luketran.identity.entity.jpa.AccountAuthJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AccountAuthJpaRepository extends JpaRepository<AccountAuthJpaEntity, UUID> {
    AccountAuthJpaEntity findByFieldTypeAndFieldValue(AuthFieldType fieldType, String fieldValue);

    List<AccountAuthJpaEntity> findAllByAccountId(UUID accountId);

    @Query("SELECT a FROM AccountAuthJpaEntity a JOIN FETCH a.account " +
           "WHERE a.fieldType = :fieldType AND a.fieldValue = :fieldValue")
    AccountAuthJpaEntity findWithAccount(@Param("fieldType") AuthFieldType fieldType, @Param("fieldValue") String fieldValue);
}
