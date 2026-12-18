package com.luketran.identity.service.impl;

import com.luketran.identity.dto.request.AppPermissionSetupItemRequest;
import com.luketran.identity.dto.request.AppPermissionSetupRequest;
import com.luketran.identity.dto.response.AppPermissionDataResponse;
import com.luketran.identity.entity.App;
import com.luketran.identity.entity.AppAccess;
import com.luketran.identity.entity.AppPermission;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.helper.ScopeHelper;
import com.luketran.identity.repository.AppAccessRepository;
import com.luketran.identity.repository.AppPermissionRepository;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.service.AppPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppPermissionServiceImpl implements AppPermissionService {

    private final AppRepository appRepository;
    private final AppPermissionRepository appPermissionRepository;
    private final AppAccessRepository appAccessRepository;

    @Override
    @Transactional
    public void setup(AppPermissionSetupRequest input) {
        // 1. Tìm App bằng appCode
        App app = appRepository.findByCodeAndDeletedAtIsNull(input.getAppCode())
                .orElseThrow(() -> new ResourceNotFoundException("App not found with code: " + input.getAppCode()));

        // 2. Lấy permissions hiện tại của app
        List<AppPermission> existing = appPermissionRepository.findAllByAppIdAndDeletedAtIsNull(app.getId());

        // 3. Xóa permissions không còn trong input
        Set<UUID> inputIds = input.getPermissions().stream()
                .map(AppPermissionSetupItemRequest::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        for (AppPermission perm : existing) {
            if (!inputIds.contains(perm.getId())) {
                perm.markDeleted(Instant.now());
            }
        }

        appPermissionRepository.flush();

        // 4. Upsert từng permission
        Map<UUID, AppPermission> existingMap = existing.stream()
                .collect(Collectors.toMap(AppPermission::getId, p -> p));

        for (AppPermissionSetupItemRequest item : input.getPermissions()) {
            AppPermission perm;
            if (item.getId() == null) {
                perm = new AppPermission();
                perm.setAppId(app.getId());
            } else {
                perm = existingMap.get(item.getId());
                if (perm == null) {
                    throw new ResourceNotFoundException("AppPermission not found");
                }
            }
            perm.setCode(item.getCode());
            perm.setName(item.getName());
            perm.setGroupName(item.getGroupName());
            perm.setDescription(item.getDescription());
            perm.setIncludePermissionCodes(item.getIncludePermissionCodes());
            if (item.getId() == null) {
                appPermissionRepository.save(perm);
            }
        }

        // 5. Sync scope — loại bỏ permission codes không còn tồn tại khỏi AppAccess.scope
        Set<String> currentCodes = input.getPermissions().stream()
                .map(AppPermissionSetupItemRequest::getCode)
                .collect(Collectors.toSet());

        List<AppAccess> appAccesses = appAccessRepository.findAllByAppIdAndDeletedAtIsNull(app.getId());
        for (AppAccess access : appAccesses) {
            if (access.getScope() != null && !access.getScope().isBlank()) {
                String filtered = ScopeHelper.filterToKnownPermissions(access.getScope(), currentCodes);
                if (!access.getScope().equals(filtered)) {
                    access.setScope(filtered);
                }
            }
        }
    }

    @Override
    public List<AppPermissionDataResponse> findAllActiveByAppCode(String appCode) {
        App app = appRepository.findByCodeAndDeletedAtIsNull(appCode)
                .orElseThrow(() -> new ResourceNotFoundException("App not found with code: " + appCode));
        return appPermissionRepository.findAllByAppIdAndDeletedAtIsNull(app.getId()).stream().map(perm -> {
            AppPermissionDataResponse dto = new AppPermissionDataResponse();
            dto.setId(perm.getId());
            dto.setAppId(perm.getAppId());
            dto.setCode(perm.getCode());
            dto.setName(perm.getName());
            dto.setGroupName(perm.getGroupName());
            dto.setDescription(perm.getDescription());
            dto.setIncludePermissionCodes(perm.getIncludePermissionCodes());
            dto.setCreatedAt(perm.getCreatedAt());
            return dto;
        }).toList();
    }

    @Override
    @Transactional
    public void softDelete(UUID id) {
        var entity = appPermissionRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("AppPermission not found"));
        entity.markDeleted(Instant.now());
    }
}
