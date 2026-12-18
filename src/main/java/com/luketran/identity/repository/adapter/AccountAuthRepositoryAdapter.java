package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.AccountAuth;
import com.luketran.identity.entity.jpa.AccountAuthJpaEntity;
import com.luketran.identity.enums.AuthFieldType;
import com.luketran.identity.mapper.AccountAuthMapper;
import com.luketran.identity.repository.AccountAuthRepository;
import com.luketran.identity.repository.jpa.AccountAuthJpaRepository;
import com.luketran.identity.repository.jpa.AccountJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AccountAuthRepositoryAdapter implements AccountAuthRepository {
    private final AccountAuthJpaRepository jpaRepository;
    private final AccountJpaRepository accountJpaRepository;
    private final AccountAuthMapper mapper;

    /**
     * @param fieldType
     * @param fieldValue
     * @return
     */
    @Override
    public Optional<AccountAuth> findByFieldTypeAndFieldValue(AuthFieldType fieldType, String fieldValue) {
        return Optional.ofNullable(mapper.toDomain(jpaRepository.findByFieldTypeAndFieldValue(fieldType, fieldValue)));
    }

    /**
     * @param fieldType
     * @param fieldValue
     * @return
     */
    @Override
    public Optional<AccountAuth> findWithAccount(AuthFieldType fieldType, String fieldValue) {
        return Optional.ofNullable(mapper.toDomain(jpaRepository.findWithAccount(fieldType, fieldValue)));
    }

    @Override
    public List<AccountAuth> findAllByAccountId(UUID accountId) {
        return jpaRepository.findAllByAccountId(accountId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    /**
     * @param id
     * @return
     */
    @Override
    public Optional<AccountAuth> findById(UUID id) {
        return Optional.empty();
    }

    /**
     * @return
     */
    @Override
    public List<AccountAuth> findAll() {
        return List.of();
    }

    /**
     * @param accountAuth
     * @return
     */
    @Override
    public AccountAuth save(AccountAuth accountAuth) {
        AccountAuthJpaEntity jpaEntity = mapper.toEntity(accountAuth);
        if (accountAuth.getAccountId() != null) {
            jpaEntity.setAccount(accountJpaRepository.getReferenceById(accountAuth.getAccountId()));
        }
        AccountAuthJpaEntity saved = jpaRepository.save(jpaEntity);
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
}
