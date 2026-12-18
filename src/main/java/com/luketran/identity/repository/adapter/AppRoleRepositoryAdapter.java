package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.AppRole;
import com.luketran.identity.entity.jpa.AppRoleJpaEntity;
import com.luketran.identity.mapper.AppRoleMapper;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.repository.AppRoleRepository;
import com.luketran.identity.repository.jpa.AppRoleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AppRoleRepositoryAdapter implements AppRoleRepository {

    private final AppRoleJpaRepository jpaRepository;
    private final AppRepository appRepository;
    private final AppRoleMapper mapper;

    @Override
    public Optional<AppRole> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<AppRole> findByCodeAndAppId(String code, UUID appId) {
        return jpaRepository.findByCodeAndAppIdAndDeletedAtIsNull(code, appId)
                .map(mapper::toDomain);
    }

    @Override
    public List<AppRole> findAllActiveByAppId(UUID appId) {
        return jpaRepository.findAllByAppIdAndDeletedAtIsNull(appId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<AppRole> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public AppRole save(AppRole domain) {
        AppRoleJpaEntity jpaEntity = mapper.toJpaEntity(domain);
        
        if (domain.getAppId() != null) {
            jpaEntity.setApp(appRepository.getReferenceById(domain.getAppId()));
        }
        
        AppRoleJpaEntity saved = jpaRepository.save(jpaEntity);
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
    public List<AppRole> findAllActive() {
        return jpaRepository.findAllByDeletedAtIsNull().stream().map(mapper::toDomain).toList();
    }

    @Override
    public void softDelete(UUID id) {
        jpaRepository.findById(id).ifPresent(entity -> {
            entity.setDeletedAt(java.time.LocalDateTime.now());
            jpaRepository.save(entity);
        });
    }
}
