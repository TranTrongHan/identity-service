package com.luketran.identity.service.impl;

import com.luketran.identity.dto.request.AppRoleCreateRequest;
import com.luketran.identity.dto.request.AppRolePermissionSetRequest;
import com.luketran.identity.dto.request.AppRoleUpdateRequest;
import com.luketran.identity.dto.response.AppRoleDataResponse;
import com.luketran.identity.entity.AppRole;
import com.luketran.identity.entity.AppRolePermission;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.repository.AppRolePermissionRepository;
import com.luketran.identity.repository.AppRoleRepository;
import com.luketran.identity.service.AppRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppRoleServiceImpl implements AppRoleService {
    private final AppRoleRepository appRoleRepository;
    private final AppRolePermissionRepository appRolePermissionRepository;

    @Override
    @Transactional
    public UUID create(AppRoleCreateRequest input) {
        AppRole role = new AppRole();
        role.setAppId(input.getAppId());
        role.setCode(input.getCode());
        role.setName(input.getName());
        AppRole saved = appRoleRepository.save(role);
        return saved.getId();
    }

    @Override
    @Transactional
    public void update(UUID id, AppRoleUpdateRequest input) {
        AppRole role = appRoleRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("AppRole not found"));
        if (input.getName() != null) role.setName(input.getName());
    }

    @Override
    public List<AppRoleDataResponse> findAll() {
        return appRoleRepository.findAllByDeletedAtIsNull().stream().map(role -> {
            AppRoleDataResponse dto = new AppRoleDataResponse();
            dto.setId(role.getId());
            dto.setAppId(role.getAppId());
            dto.setCode(role.getCode());
            dto.setName(role.getName());
            dto.setCreatedAt(role.getCreatedAt());
            return dto;
        }).toList();
    }

    @Override
    @Transactional
    public void softDelete(UUID id) {
        var entity = appRoleRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("AppRole not found"));
        entity.markDeleted(Instant.now());
    }

    @Override
    @Transactional
    public void setPermissions(UUID roleId, AppRolePermissionSetRequest input) {
        AppRole role = appRoleRepository.findByIdAndDeletedAtIsNull(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("AppRole not found"));

        appRolePermissionRepository.deleteAllByRoleId(roleId);
        // Delete old pairs before Hibernate inserts replacements under the unique constraint.
        appRolePermissionRepository.flush();

        for (UUID permissionId : input.getPermissionIds()) {
            AppRolePermission rp = new AppRolePermission();
            rp.setAppId(role.getAppId());
            rp.setRoleId(roleId);
            rp.setPermissionId(permissionId);
            appRolePermissionRepository.save(rp);
        }
    }
}
