package com.luketran.identity.service;

import com.luketran.identity.config.IdentityAuditor;
import com.luketran.identity.config.SetupProperties;
import com.luketran.identity.dto.request.AccountCreateInputRequest;
import com.luketran.identity.dto.request.AppAccessCreateRequest;
import com.luketran.identity.dto.request.AppCreateRequest;
import com.luketran.identity.dto.request.InitializeRequest;
import com.luketran.identity.exception.AccessDeniedException;
import com.luketran.identity.exception.IdentityErrorCode;
import com.luketran.identity.helper.RandomHelper;
import error.BaseException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class SetupService {
    private final SetupProperties properties;
    private final JdbcTemplate jdbc;
    private final IdentityAuditor auditor;
    private final AppService apps;
    private final AccountService accounts;
    private final AppAccessService accesses;

    @Transactional
    public void initialize(String secret, InitializeRequest input) {
        properties.check(secret);
        // BCrypt accepts 72 bytes, including the 15 ASCII bytes appended by AccountService.
        if (input.getPassword().getBytes(StandardCharsets.UTF_8).length > 57) {
            throw new BaseException(IdentityErrorCode.PASSWORD_TOO_LONG, 400);
        }
        Boolean available = jdbc.queryForObject(
                "select initialized_at is null from setup_state where singleton for update", Boolean.class);
        properties.check(secret); // The deadline may have elapsed while waiting for the lock.
        if (!Boolean.TRUE.equals(available)) {
            throw new AccessDeniedException();
        }
        auditor.bootstrap();
        var app = new AppCreateRequest();
        app.setCode("IDENTITY");
        app.setName("Identity Service");
        app.setSigningKey(RandomHelper.generateSecretKey(128));
        apps.create(app);

        var account = new AccountCreateInputRequest();
        account.setName(input.getUsername());
        account.setUserName(input.getUsername());
        account.setEmail(input.getEmail());
        account.setPassword(input.getPassword());

        var access = new AppAccessCreateRequest();
        access.setAccountId(accounts.create(account));
        access.setAppCode(app.getCode());
        access.setScope("admin");
        accesses.create(access);
        jdbc.update("update setup_state set initialized_at = clock_timestamp() where singleton");
    }
}
