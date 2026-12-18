package com.luketran.identity.service;

import com.luketran.identity.entity.AccountSession;

import java.util.UUID;

public interface AccountSessionService {
    public AccountSession createOrExtend(UUID accountId, UUID appId );
    public AccountSession getById(UUID sessionId);
    public AccountSession extend(UUID sessionId);
}
