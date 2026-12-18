package com.luketran.identity.service.impl;

import com.luketran.identity.entity.AccountSession;
import com.luketran.identity.entity.App;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.repository.AccountSessionRepository;
import com.luketran.identity.service.AccountSessionService;
import com.luketran.identity.service.AppService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountSessionServiceImpl implements AccountSessionService {
    private final AccountSessionRepository accountSessionRepository;
    private final AppService appService;

    /**
     * @param accountId
     * @param appId
     * @return
     */
    @Override
    public AccountSession createOrExtend(UUID accountId, UUID appId) {
        App app = appService.findById(appId);
        Optional<AccountSession> existing = accountSessionRepository.findByAccountIdAndAppIdAndDeletedAtIsNull(accountId, appId);

        if (existing.isEmpty()) {
            AccountSession session = new AccountSession();
            session.setAccountId(accountId);
            session.setAppId(appId);
            session.setExpiredAt(Instant.now().plus(app.getSessionLifetimeMinutes(), ChronoUnit.MINUTES));

            return accountSessionRepository.save(session);
        } else {
            AccountSession session = existing.get();
            session.setExpiredAt(Instant.now().plus(app.getSessionLifetimeMinutes(), ChronoUnit.MINUTES));
            return accountSessionRepository.save(session);
        }
    }

    /**
     * @param sessionId
     * @return
     */
    @Override
    public AccountSession getById(UUID sessionId) {
        return accountSessionRepository.findByIdAndDeletedAtIsNull(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Account Session not found"));
    }

    /**
     * @param sessionId
     * @return
     */
    @Override
    public AccountSession extend(UUID sessionId) {
        AccountSession accountSession = this.getById(sessionId);
        App app = appService.findById(accountSession.getAppId());
        accountSession.setExpiredAt(Instant.now().plus(app.getSessionLifetimeMinutes(), ChronoUnit.MINUTES));
        return accountSessionRepository.save(accountSession);

    }


}
