package com.luketran.identity.service;

import com.luketran.identity.dto.request.AppRoleCreateRequest;
import com.luketran.identity.dto.request.AppRolePermissionSetRequest;
import com.luketran.identity.dto.request.AppRoleUpdateRequest;
import com.luketran.identity.dto.response.AppRoleDataResponse;

import java.util.List;
import java.util.UUID;

public interface AppRoleService {

    UUID create(AppRoleCreateRequest input);

    void update(UUID id, AppRoleUpdateRequest input);

    List<AppRoleDataResponse> findAll();

    void softDelete(UUID id);

    void setPermissions(UUID roleId, AppRolePermissionSetRequest input);
}
