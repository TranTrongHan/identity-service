package com.luketran.identity.repository;

import com.luketran.identity.entity.AccountSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountSessionRepository extends JpaRepository<AccountSession, UUID> {

    @Query("select s.accountId from AccountSession s where s.id = :sessionId and s.deletedAt is null")
    Optional<UUID> findAccountIdBySessionId(@Param("sessionId") UUID sessionId);

    Optional<AccountSession> findByIdAndAccountIdAndDeletedAtIsNull(UUID id, UUID accountId);
    Optional<AccountSession> findByAccountIdAndAppIdAndDeletedAtIsNull(UUID accountId, UUID appId);
    void deleteAllByAccountId(UUID accountId);

    @EntityGraph(attributePaths = "app")
    List<AccountSession> findAllByAccountIdAndDeletedAtIsNullAndAppDeletedAtIsNull(UUID accountId);
}
