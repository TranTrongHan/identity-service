package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.AppGoogleState;
import com.luketran.identity.entity.jpa.AppGoogleStateJpaEntity;
import com.luketran.identity.mapper.AppGoogleStateMapper;
import com.luketran.identity.repository.AppGoogleStateRepository;
import com.luketran.identity.repository.jpa.AppGoogleStateJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AppGoogleStateRepositoryAdapter implements AppGoogleStateRepository {

    private final AppGoogleStateJpaRepository jpaRepository;
    private final AppGoogleStateMapper mapper;

    @Override
    public Optional<AppGoogleState> findByAppIdAndState(UUID appId, UUID state) {
        return jpaRepository.findByAppIdAndState(appId, state).map(mapper::toDomain);
    }

    @Override
    public AppGoogleState save(AppGoogleState entity) {
        AppGoogleStateJpaEntity jpaEntity = mapper.toJpaEntity(entity);
        AppGoogleStateJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
