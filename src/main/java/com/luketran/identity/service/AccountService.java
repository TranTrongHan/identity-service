package com.luketran.identity.service;

import com.luketran.identity.dto.request.AccountAuthInputRequest;
import com.luketran.identity.dto.request.AccountCreateInputRequest;
import com.luketran.identity.dto.request.AccountFilterRequest;
import com.luketran.identity.dto.request.AdminResetPasswordRequest;
import com.luketran.identity.dto.response.PageResponse;
import com.luketran.identity.dto.response.account.AccountDetailDataResponse;
import com.luketran.identity.entity.Account;

import java.util.UUID;

public interface AccountService {
    UUID create(AccountCreateInputRequest input);

    void setAuthField(Account account, AccountAuthInputRequest input);

    void resetPassword(UUID accountId, AdminResetPasswordRequest input);

    void unlockAccount(UUID accountId);

    AccountDetailDataResponse retreive(UUID accountId);

    PageResponse<AccountDetailDataResponse.AccountListItem> getPage(AccountFilterRequest filter);

    void softDelete(UUID accountId);
}
