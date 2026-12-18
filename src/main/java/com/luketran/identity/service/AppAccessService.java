package com.luketran.identity.service;

import com.luketran.identity.dto.request.AppAccessCreateRequest;
import com.luketran.identity.dto.request.AppAccessUpdateRequest;
import com.luketran.identity.dto.response.AppAccessDataResponse;

import java.util.UUID;

public interface AppAccessService {

    UUID create(AppAccessCreateRequest input);

    void update(UUID id, AppAccessUpdateRequest input);

    AppAccessDataResponse getByAppCodeAndAccountId(String appCode, UUID accountId);

    void softDelete(UUID id);
}
