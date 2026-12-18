package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.Account;
import com.luketran.identity.entity.AccountSession;
import com.luketran.identity.entity.App;
import com.luketran.identity.entity.jpa.AccountSessionJpaEntity;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.mapper.AccountSessionMapper;
import com.luketran.identity.repository.AccountSessionRepository;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.repository.jpa.AccountJpaRepository;
import com.luketran.identity.repository.jpa.AccountSessionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Repository
public class AccountSessionRepositoryAdapter implements AccountSessionRepository {
    private final AccountSessionJpaRepository jpaRepository;
    private final AccountJpaRepository accountJpaRepository;
    private final AppRepository appRepository;
    private final AccountSessionMapper mapper;
    /**
     * @param id
     * @return
     */
    @Override
    public Optional<AccountSession> findActiveById(UUID id) {
        return Optional.empty();
    }

    /**
     * @param before
     */
    @Override
    public void deleteAllExpiredBefore(LocalDateTime before) {

    }

    /**
     * @param accountId
     * @param appId
     * @return
     */
    @Override
    public Optional<AccountSession> findByAccountIdAndAppId(UUID accountId, UUID appId) {
        return Optional.ofNullable(mapper.toDomain(jpaRepository.findByAccountIdAndAppId(accountId, appId)));
    }

    /**
     * @param id
     * @return
     */
    @Override
    public Optional<AccountSession> findById(UUID id) {

        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    /**
     * @return
     */
    @Override
    public List<AccountSession> findAll() {
        return List.of();
    }

    /**
     * @param entity
     * @return
     */
    @Override
    public AccountSession save(AccountSession entity) {
        AccountSessionJpaEntity accountSessionJpaEntity = mapper.toEntity(entity);
        if (entity.getAccountId() != null) {
            accountSessionJpaEntity.setAccount(accountJpaRepository.getReferenceById(entity.getAccountId()));
        }
        if (entity.getAppId() != null) {
            accountSessionJpaEntity.setApp(appRepository.getReferenceById(entity.getAppId()));
        }
        AccountSessionJpaEntity saved = jpaRepository.save(accountSessionJpaEntity);
        return mapper.toDomain(saved);
    }

    /**
     * @param id
     */
    @Override
    public void deleteById(UUID id) {

    }

    /**
     * @param id
     * @return
     */
    @Override
    public boolean existsById(UUID id) {
        return false;
    }

    @Override
    public void deleteAllByAccountId(UUID accountId) {
        jpaRepository.deleteAllByAccountId(accountId);
    }
}
