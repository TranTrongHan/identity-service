package com.luketran.identity.service.impl;

import com.luketran.identity.dto.request.AppAccessCreateRequest;
import com.luketran.identity.dto.request.AppAccessUpdateRequest;
import com.luketran.identity.dto.response.AppAccessDataResponse;
import com.luketran.identity.entity.App;
import com.luketran.identity.entity.AppAccess;
import com.luketran.identity.entity.AppPermission;
import com.luketran.identity.entity.AppRole;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.helper.ScopeHelper;
import com.luketran.identity.repository.AppAccessRepository;
import com.luketran.identity.repository.AppPermissionRepository;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.repository.AppRoleRepository;
import com.luketran.identity.service.AppAccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AppAccessServiceImpl implements AppAccessService {

    private final AppRepository appRepository;
    private final AppAccessRepository appAccessRepository;
    private final AppRoleRepository appRoleRepository;
    private final AppPermissionRepository appPermissionRepository;

    @Override
    @Transactional
    public UUID create(AppAccessCreateRequest input) {
        // 1. Resolve App
        App app = appRepository.findByCodeAndDeletedAtIsNull(input.getAppCode())
                .orElseThrow(() -> new ResourceNotFoundException("App not found with code: " + input.getAppCode()));

        // 2. Resolve Role (optional)
        UUID roleId = null;
        if (input.getRoleCode() != null && !input.getRoleCode().isBlank()) {
            AppRole role = appRoleRepository.findByCodeAndAppIdAndDeletedAtIsNull(input.getRoleCode(), app.getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "AppRole not found with code: " + input.getRoleCode() + " in app: " + input.getAppCode()));
            roleId = role.getId();
        }

        // 3. Validate scope
        String scope = validateScope(input.getScope(), app.getId());

        // 4. Create AppAccess
        AppAccess access = new AppAccess();
        access.setAccountId(input.getAccountId());
        access.setAppId(app.getId());
        access.setRoleId(roleId);
        access.setScope(scope);

        AppAccess saved = appAccessRepository.save(access);
        return saved.getId();
    }

    @Override
    @Transactional
    public void update(UUID id, AppAccessUpdateRequest input) {
        // 1. Find existing
        AppAccess access = appAccessRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("AppAccess not found"));

        // 2. Resolve role if changed
        if (input.getRoleCode() != null) {
            if (input.getRoleCode().isBlank()) {
                // Empty string = remove role
                access.setRoleId(null);
            } else {
                AppRole role = appRoleRepository.findByCodeAndAppIdAndDeletedAtIsNull(input.getRoleCode(), access.getAppId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "AppRole not found with code: " + input.getRoleCode()));
                access.setRoleId(role.getId());
            }
        }

        // 3. Validate scope if changed
        if (input.getScope() != null) {
            access.setScope(validateScope(input.getScope(), access.getAppId()));
        }
    }

    @Override
    public AppAccessDataResponse getByAppCodeAndAccountId(String appCode, UUID accountId) {
        App app = appRepository.findByCodeAndDeletedAtIsNull(appCode)
                .orElseThrow(() -> new ResourceNotFoundException("App not found with code: " + appCode));

        AppAccess access = appAccessRepository.findByAccountIdAndAppIdAndDeletedAtIsNull(accountId, app.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "AppAccess not found for account " + accountId + " in app " + appCode));
        return new AppAccessDataResponse(access.getId(), access.getAccountId(), access.getAppId(),
                access.getRoleId(), access.getScope(), access.getCreatedAt(), access.getDeletedAt(), null, null);
    }

    @Override
    @Transactional
    public void softDelete(UUID id) {
        var entity = appAccessRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException("AppAccess not found"));
        entity.markDeleted(Instant.now());
    }

    private String validateScope(String scope, UUID appId) {
        if (scope == null || scope.isBlank()) {
            return "";
        }

        Set<String> knownCodes = appPermissionRepository.findAllByAppIdAndDeletedAtIsNull(appId).stream()
                .map(AppPermission::getCode)
                .collect(Collectors.toSet());

        return ScopeHelper.filterToKnownPermissions(scope, knownCodes);
    }
}
