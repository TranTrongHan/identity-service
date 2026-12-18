package com.luketran.identity.service;

import com.luketran.identity.dto.request.AppCreateRequest;
import com.luketran.identity.dto.request.AppUpdateRequest;
import com.luketran.identity.dto.response.AppDataResponse;
import com.luketran.identity.entity.App;

import java.util.List;
import java.util.UUID;

public interface AppService {

    App findById(UUID appId);

    UUID create(AppCreateRequest input);

    void update(UUID id, AppUpdateRequest input);

    List<AppDataResponse> findAll();

    void softDelete(UUID id);
}
