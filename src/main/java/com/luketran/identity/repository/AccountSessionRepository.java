package com.luketran.identity.repository;

import com.luketran.identity.entity.AccountSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountSessionRepository extends JpaRepository<AccountSession, UUID> {
    Optional<AccountSession> findByAccountIdAndAppId(UUID accountId, UUID appId);
    void deleteAllByAccountId(UUID accountId);

    @EntityGraph(attributePaths = "app")
    List<AccountSession> findAllByAccountId(UUID accountId);
}
