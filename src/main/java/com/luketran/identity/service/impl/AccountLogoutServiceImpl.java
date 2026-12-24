package com.luketran.identity.service.impl;

import com.luketran.identity.entity.Account;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.repository.AccountRepository;
import com.luketran.identity.repository.AccountSessionRepository;
import com.luketran.identity.service.AccountLogoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountLogoutServiceImpl implements AccountLogoutService {
    private final AccountRepository accountRepository;
    private final AccountSessionRepository accountSessionRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean checkForceLogout(UUID accountId, long tokenVersion) {
        return accountRepository.findByIdAndDeletedAtIsNull(accountId)
                .map(account -> account.getTokenVersion() != tokenVersion)
                .orElse(true);
    }

    @Override
    @Transactional
    public void createForceLogout(UUID accountId) {
        Account account = accountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        account.incrementTokenVersion();
        accountSessionRepository.deleteAllByAccountId(accountId);
    }
}
