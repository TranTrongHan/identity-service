package com.luketran.identity.service;

import com.luketran.identity.dto.request.AppPermissionSetupRequest;
import com.luketran.identity.dto.response.AppPermissionDataResponse;

import java.util.List;
import java.util.UUID;

public interface AppPermissionService {

    void setup(AppPermissionSetupRequest input);

    List<AppPermissionDataResponse> findAllActiveByAppCode(String appCode);

    void softDelete(UUID id);
}
