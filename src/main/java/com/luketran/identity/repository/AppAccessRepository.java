package com.luketran.identity.repository;

import com.luketran.identity.entity.AppAccess;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppAccessRepository extends BaseRepository<AppAccess> {

    Optional<AppAccess> findByAccountIdAndAppId(UUID accountId, UUID appId);

    List<AppAccess> findAllActiveByAppId(UUID appId);

    AppAccess save(AppAccess appAccess);

    void deleteById(UUID id);

    void softDelete(UUID id);
}
