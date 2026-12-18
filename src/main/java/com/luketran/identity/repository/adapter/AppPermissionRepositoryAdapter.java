package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.AppPermission;
import com.luketran.identity.entity.jpa.AppPermissionJpaEntity;
import com.luketran.identity.mapper.AppPermissionMapper;
import com.luketran.identity.repository.AppPermissionRepository;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.repository.jpa.AppPermissionJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AppPermissionRepositoryAdapter implements AppPermissionRepository {

    private final AppPermissionJpaRepository jpaRepository;
    private final AppRepository appRepository;
    private final AppPermissionMapper mapper;

    @Override
    public Optional<AppPermission> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AppPermission> findAllActiveByAppId(UUID appId) {
        return jpaRepository.findAllByAppIdAndDeletedAtIsNull(appId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<AppPermission> findAllByAppId(UUID appId) {
        return jpaRepository.findAllByAppId(appId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<AppPermission> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public AppPermission save(AppPermission domain) {
        AppPermissionJpaEntity jpaEntity = mapper.toJpaEntity(domain);
        
        if (domain.getAppId() != null) {
            jpaEntity.setApp(appRepository.getReferenceById(domain.getAppId()));
        }
        
        AppPermissionJpaEntity saved = jpaRepository.save(jpaEntity);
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
