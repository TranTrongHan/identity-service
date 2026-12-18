package com.luketran.identity.service.impl;

import com.luketran.identity.dto.request.AppCreateRequest;
import com.luketran.identity.dto.request.AppUpdateRequest;
import com.luketran.identity.dto.response.AppDataResponse;
import com.luketran.identity.entity.App;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.repository.AppRepository;
import com.luketran.identity.service.AppService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AppServiceImpl implements AppService {
    private final AppRepository appRepository;

    @Override
    public App findById(UUID appId) {
        return appRepository.findByIdAndDeletedAtIsNull(appId)
                .orElseThrow(() -> new ResourceNotFoundException("App not found"));
    }

    @Override
    @Transactional
    public UUID create(AppCreateRequest input) {
        App app = new App();
        app.setCode(input.getCode());
        app.setName(input.getName());
        app.setDescription(input.getDescription());
        app.setSigningKey(input.getSigningKey());
        app.setTokenLifetimeMinutes(input.getTokenLifetimeMinutes());
        app.setSessionLifetimeMinutes(input.getSessionLifetimeMinutes());
        App saved = appRepository.save(app);
        return saved.getId();
    }

    @Override
    @Transactional
    public void update(UUID id, AppUpdateRequest input) {
        App app = findById(id);
        if (input.getName() != null) app.setName(input.getName());
        if (input.getDescription() != null) app.setDescription(input.getDescription());
        if (input.getTokenLifetimeMinutes() != null) app.setTokenLifetimeMinutes(input.getTokenLifetimeMinutes());
        if (input.getSessionLifetimeMinutes() != null) app.setSessionLifetimeMinutes(input.getSessionLifetimeMinutes());
    }

    @Override
    public List<AppDataResponse> findAll() {
        return appRepository.findAllByDeletedAtIsNull().stream().map(app -> {
            AppDataResponse dto = new AppDataResponse();
            dto.setId(app.getId());
            dto.setCode(app.getCode());
            dto.setName(app.getName());
            dto.setDescription(app.getDescription());
            dto.setTokenLifetimeMinutes(app.getTokenLifetimeMinutes());
            dto.setSessionLifetimeMinutes(app.getSessionLifetimeMinutes());
            dto.setCreatedAt(app.getCreatedAt());
            return dto;
        }).toList();
    }

    @Override
    @Transactional
    public void softDelete(UUID id) {
        findById(id).markDeleted(Instant.now());
    }
}
