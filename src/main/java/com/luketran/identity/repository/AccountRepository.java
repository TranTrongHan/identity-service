package com.luketran.identity.repository;

import com.luketran.identity.entity.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    Optional<Account> findByIdAndDeletedAtIsNull(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id and a.deletedAt is null")
    Optional<Account> findByIdForUpdate(@Param("id") UUID id);

    @Query("SELECT a FROM Account a WHERE " +
           "(:name IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :name, '%'))) AND " +
           "(:active IS NULL OR (:active = true AND a.deletedAt IS NULL) OR (:active = false AND a.deletedAt IS NOT NULL))")
    Page<Account> findFiltered(@Param("name") String name,
                               @Param("active") Boolean active,
                               Pageable pageable);
}
