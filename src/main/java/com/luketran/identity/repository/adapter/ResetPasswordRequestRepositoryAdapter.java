package com.luketran.identity.repository.adapter;

import com.luketran.identity.entity.ResetPasswordRequest;
import com.luketran.identity.entity.jpa.ResetPasswordRequestJpaEntity;
import com.luketran.identity.mapper.ResetPasswordRequestMapper;
import com.luketran.identity.repository.ResetPasswordRequestRepository;
import com.luketran.identity.repository.jpa.ResetPasswordRequestJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ResetPasswordRequestRepositoryAdapter implements ResetPasswordRequestRepository {

    private final ResetPasswordRequestJpaRepository jpaRepository;
    private final ResetPasswordRequestMapper mapper;

    @Override
    public Optional<ResetPasswordRequest> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public ResetPasswordRequest save(ResetPasswordRequest entity) {
        ResetPasswordRequestJpaEntity jpaEntity = mapper.toJpaEntity(entity);
        ResetPasswordRequestJpaEntity saved = jpaRepository.save(jpaEntity);
        return mapper.toDomain(saved);
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
    }
}
