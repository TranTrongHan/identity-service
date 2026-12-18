package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.AppAccess;
import com.luketran.identity.entity.jpa.AppAccessJpaEntity;
import com.luketran.identity.mapper.AppAccessMapper;
import com.luketran.identity.repository.AppAccessRepository;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.repository.jpa.AccountJpaRepository;
import com.luketran.identity.repository.jpa.AppAccessJpaRepository;
import com.luketran.identity.repository.jpa.AppRoleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AppAccessRepositoryAdapter implements AppAccessRepository {

    private final AppAccessJpaRepository jpaRepository;
    private final AccountJpaRepository accountJpaRepository;
    private final AppRepository appRepository;
    private final AppRoleJpaRepository appRoleJpaRepository;
    private final AppAccessMapper mapper;

    @Override
    public Optional<AppAccess> findByAccountIdAndAppId(UUID accountId, UUID appId) {
        return jpaRepository.findByAccountIdAndAppIdAndDeletedAtIsNull(accountId, appId)
                .map(mapper::toDomain);
    }

    @Override
    public List<AppAccess> findAllActiveByAppId(UUID appId) {
        return jpaRepository.findAllByAppIdAndDeletedAtIsNull(appId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<AppAccess> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AppAccess> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public AppAccess save(AppAccess domain) {
        AppAccessJpaEntity jpaEntity = mapper.toJpaEntity(domain);
        
        if (domain.getAccountId() != null) {
            jpaEntity.setAccount(accountJpaRepository.getReferenceById(domain.getAccountId()));
        }
        if (domain.getAppId() != null) {
            jpaEntity.setApp(appRepository.getReferenceById(domain.getAppId()));
        }
        if (domain.getRoleId() != null) {
            jpaEntity.setRole(appRoleJpaRepository.getReferenceById(domain.getRoleId()));
        }
        
        AppAccessJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsById(UUID id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public void softDelete(UUID id) {
        jpaRepository.findById(id).ifPresent(entity -> {
            entity.setDeletedAt(java.time.LocalDateTime.now());
            jpaRepository.save(entity);
        });
    }
}
