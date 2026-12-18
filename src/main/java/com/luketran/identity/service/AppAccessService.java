package com.luketran.identity.service;

import com.luketran.identity.dto.request.AppAccessCreateRequest;
import com.luketran.identity.dto.request.AppAccessUpdateRequest;
import com.luketran.identity.entity.AppAccess;

import java.util.UUID;

public interface AppAccessService {

    UUID create(AppAccessCreateRequest input);

    void update(UUID id, AppAccessUpdateRequest input);

    AppAccess getByAppCodeAndAccountId(String appCode, UUID accountId);

    void softDelete(UUID id);
}
