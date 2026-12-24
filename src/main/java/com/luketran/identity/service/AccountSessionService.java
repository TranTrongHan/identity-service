package com.luketran.identity.service;

import com.luketran.identity.entity.AccountSession;

import java.util.UUID;

public interface AccountSessionService {
    AccountSession createOrExtend(UUID accountId, UUID appId);
    UUID getAccountId(UUID sessionId);
    AccountSession getActiveSession(UUID sessionId, UUID accountId);
}
