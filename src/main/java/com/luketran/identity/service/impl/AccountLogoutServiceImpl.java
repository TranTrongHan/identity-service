package com.luketran.identity.service.impl;

import com.luketran.identity.entity.AccountLogout;
import com.luketran.identity.repository.AccountLogoutRepository;
import com.luketran.identity.repository.AccountSessionRepository;
import com.luketran.identity.service.AccountLogoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AccountLogoutServiceImpl implements AccountLogoutService {
    private final AccountLogoutRepository accountLogoutRepository;
    private final AccountSessionRepository accountSessionRepository;

    @Override
    @Transactional
    public boolean checkForceLogout(UUID accountId) {
        boolean isExisted = accountLogoutRepository.findByAccountIdAndDeletedAtIsNull(accountId).isPresent();
        if (isExisted) {
            accountLogoutRepository.deleteByAccountId(accountId);
            return true;
        }
        return false;
    }

    @Override
    @Transactional
    public void createForceLogout(UUID accountId) {
        // 1. Xóa toàn bộ sessions (invalidate refresh tokens)
        accountSessionRepository.deleteAllByAccountId(accountId);

        // 2. Tạo flag nếu chưa có
        if (accountLogoutRepository.findByAccountIdAndDeletedAtIsNull(accountId).isEmpty()) {
            AccountLogout logout = new AccountLogout();
            logout.setAccountId(accountId);
            accountLogoutRepository.save(logout);
        }
    }

    @Override
    public boolean isForceLoggedOut(UUID accountId) {
        return accountLogoutRepository.findByAccountIdAndDeletedAtIsNull(accountId).isPresent();
    }
}
