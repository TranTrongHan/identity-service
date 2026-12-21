package com.luketran.identity.service.impl;

import com.luketran.identity.dto.request.AccountAuthInputRequest;
import com.luketran.identity.dto.request.AccountCreateInputRequest;
import com.luketran.identity.dto.request.AccountFilterRequest;
import com.luketran.identity.dto.request.AdminResetPasswordRequest;
import com.luketran.identity.dto.response.PageResponse;
import com.luketran.identity.dto.response.account.AccountDetailDataResponse;
import com.luketran.identity.entity.Account;
import com.luketran.identity.entity.AccountAuth;
import com.luketran.identity.enums.AuthFieldType;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.helper.PasswordHelper;
import com.luketran.identity.exception.IdentityErrorCode;
import com.luketran.identity.helper.RandomHelper;
import error.BaseException;
import com.luketran.identity.repository.AccountAuthRepository;
import com.luketran.identity.repository.AccountRepository;
import com.luketran.identity.repository.AccountSessionRepository;
import com.luketran.identity.repository.AppAccessRepository;
import com.luketran.identity.service.AccountService;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AccountServiceImpl implements AccountService {
    AccountRepository accountRepository;
    AccountAuthRepository accountAuthRepository;
    AccountSessionRepository accountSessionRepository;
    AppAccessRepository appAccessRepository;

    @Override
    @Transactional
    public UUID create(AccountCreateInputRequest input) {
        Account account = new Account();
        account.setName(input.getName());

        String secretKey = RandomHelper.generateSecretKey();
        account.setSecretKey(secretKey);
        account.setPassword(PasswordHelper.hashPassword(input.getPassword(), secretKey));

        Account savedAccount = accountRepository.save(account);

        if (input.getUserName() != null && !input.getUserName().isEmpty()) {
            createAuthField(savedAccount, AuthFieldType.USERNAME, input.getUserName());
        }
        if (input.getPhoneNumber() != null && !input.getPhoneNumber().isEmpty()) {
            createAuthField(savedAccount, AuthFieldType.PHONE, input.getPhoneNumber());
        }
        if (input.getEmail() != null && !input.getEmail().isEmpty()) {
            createAuthField(savedAccount, AuthFieldType.EMAIL, input.getEmail());
        }

        return savedAccount.getId();
    }

    private void createAuthField(Account account, AuthFieldType fieldType, String fieldValue) {
        Optional<AccountAuth> existing = accountAuthRepository.findByFieldTypeAndFieldValueAndDeletedAtIsNull(fieldType, fieldValue);
        if (existing.isPresent()) {
            throw new BaseException(IdentityErrorCode.AUTH_FIELD_EXISTS, 400);
        }

        AccountAuth auth = new AccountAuth();
        auth.setAccountId(account.getId());
        auth.setFieldType(fieldType);
        auth.setFieldValue(fieldValue);
        accountAuthRepository.save(auth);
    }

    @Override
    @Transactional
    public void setAuthField(Account account, AccountAuthInputRequest input) {
        AuthFieldType fieldType = AuthFieldType.fromValue(input.getFieldType());
        List<AccountAuth> accountAuths = accountAuthRepository.findAllByAccountIdAndDeletedAtIsNull(account.getId());

        for (AccountAuth aa : accountAuths) {
            if (aa.getFieldType() == fieldType) {
                // Check uniqueness before updating
                Optional<AccountAuth> duplicate = accountAuthRepository.findByFieldTypeAndFieldValueAndDeletedAtIsNull(fieldType, input.getFieldValue());
                if (duplicate.isPresent() && !duplicate.get().getId().equals(aa.getId())) {
                    throw new BaseException(IdentityErrorCode.AUTH_FIELD_EXISTS, 400);
                }
                aa.setFieldValue(input.getFieldValue());
                accountAuthRepository.save(aa);
                return;
            }
        }

        // Not found — create new
        createAuthField(account, fieldType, input.getFieldValue());
    }

    /**
     * @param accountId
     */
    @Override
    public void resetPassword(UUID accountId, AdminResetPasswordRequest input) {
        Account account = accountRepository.findByIdAndDeletedAtIsNull(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        account.setPassword(PasswordHelper.hashPassword(input.getNewPassword(), account.getSecretKey()));
        accountRepository.save(account);
    }

    /**
     * @param accountId
     */
    @Override
    public void unlockAccount(UUID accountId) {
        Account account = accountRepository.findByIdAndDeletedAtIsNull(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        account.setAccessDeniedUntil(null);
        account.setWrongLoginCount(0);
        accountRepository.save(account);
    }

    /**
     * @param accountId
     * @return
     */
    @Override
    @Transactional(readOnly = true)
    public AccountDetailDataResponse retreive(UUID accountId) {
        Account account = accountRepository.findByIdAndDeletedAtIsNull(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        AccountDetailDataResponse response = new AccountDetailDataResponse();
        response.setId(account.getId());
        response.setCreatedAt(account.getCreatedAt());
        response.setDeletedAt(account.getDeletedAt());
        response.setName(account.getName());
        response.setAvatarUrl(account.getAvatarUrl());
        response.setWrongLoginCount(account.getWrongLoginCount());
        response.setAccessDeniedUntil(account.getAccessDeniedUntil());

        // Map auth methods
        response.setAuthMethods(accountAuthRepository.findAllByAccountIdAndDeletedAtIsNull(accountId).stream().map(auth -> {
            var item = new AccountDetailDataResponse.AuthMethodItem();
            item.setId(auth.getId());
            item.setFieldType(auth.getFieldType().name());
            item.setFieldValue(auth.getFieldValue());
            return item;
        }).toList());

        // Map app accesses
        response.setAppAccesses(appAccessRepository.findAllByAccountIdAndDeletedAtIsNullAndAppDeletedAtIsNull(accountId).stream().map(access -> {
            var item = new AccountDetailDataResponse.AppAccessItem();
            item.setId(access.getId());
            item.setAppCode(access.getApp() != null ? access.getApp().getCode() : null);
            item.setAppName(access.getApp() != null ? access.getApp().getName() : null);
            item.setRoleCode(access.getRole() != null && access.getRole().getDeletedAt() == null ? access.getRole().getCode() : null);
            item.setRoleName(access.getRole() != null && access.getRole().getDeletedAt() == null ? access.getRole().getName() : null);
            item.setScope(access.getScope());
            return item;
        }).toList());

        // Map sessions
        response.setSessions(accountSessionRepository.findAllByAccountIdAndDeletedAtIsNullAndAppDeletedAtIsNull(accountId).stream().map(session -> {
            var item = new AccountDetailDataResponse.SessionItem();
            item.setId(session.getId());
            item.setAppCode(session.getApp() != null ? session.getApp().getCode() : null);
            item.setExpiredAt(session.getExpiredAt());
            item.setCreatedAt(session.getCreatedAt());
            return item;
        }).toList());

        return response;
    }

    @Override
    public PageResponse<AccountDetailDataResponse.AccountListItem> getPage(AccountFilterRequest filter) {
        Boolean active = switch (filter.getStatus()) {
            case ACTIVE -> true;
            case INACTIVE -> false;
            case null -> null;
            case ALL -> null;
        };
        var pageable = PageRequest.of(Math.max(filter.getPage(), 1) - 1, filter.getSize(), Sort.by("createdAt").descending());
        var accounts = accountRepository.findFiltered(filter.getName(), active, pageable);

        List<AccountDetailDataResponse.AccountListItem> items = accounts.stream().map(account -> {
            var item = new AccountDetailDataResponse.AccountListItem();
            item.setId(account.getId());
            item.setName(account.getName());
            item.setAvatarUrl(account.getAvatarUrl());
            item.setCreatedAt(account.getCreatedAt());
            item.setDeletedAt(account.getDeletedAt());
            return item;
        }).toList();

        return PageResponse.of(items, accounts.getTotalElements(), filter.getPage(), filter.getSize());
    }

    @Override
    @Transactional
    public void softDelete(UUID accountId) {
        var entity = accountRepository.findByIdAndDeletedAtIsNull(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));
        entity.markDeleted(Instant.now());
    }
}
