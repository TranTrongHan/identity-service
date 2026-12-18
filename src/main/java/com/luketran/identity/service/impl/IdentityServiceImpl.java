package com.luketran.identity.service.impl;

import com.luketran.identity.config.IdentityAuditor;
import com.luketran.identity.dto.request.*;
import com.luketran.identity.dto.response.GoogleAuthUrlResponse;
import com.luketran.identity.dto.response.ResetPasswordDataResponse;
import com.luketran.identity.dto.response.TokenDataResponse;
import com.luketran.identity.entity.*;
import com.luketran.identity.enums.AuthFieldType;
import com.luketran.identity.enums.SettingCode;
import com.luketran.identity.exception.AuthenticationException;
import com.luketran.identity.exception.BruteForceException;
import com.luketran.identity.exception.ResourceNotFoundException;
import com.luketran.identity.exception.SessionInvalidException;
import com.luketran.identity.helper.PasswordHelper;
import com.luketran.identity.helper.RandomHelper;
import com.luketran.identity.helper.ScopeHelper;
import com.luketran.identity.repository.*;
import com.luketran.identity.service.AccountSessionService;
import com.luketran.identity.service.GoogleOAuthClient;
import com.luketran.identity.service.IdentityService;
import com.luketran.identity.service.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class IdentityServiceImpl implements IdentityService {
    private final IdentityAuditor auditor;
    private final AppRepository appRepository;
    private final AccountAuthRepository accountAuthRepository;
    private final AccountRepository accountRepository;
    private final SettingRepository settingRepository;
    private final AccountSessionService accountSessionService;
    private final AppAccessRepository appAccessRepository;
    private final AppRoleRepository appRoleRepository;
    private final AppRolePermissionRepository appRolePermissionRepository;
    private final AppPermissionRepository appPermissionRepository;
    private final TokenService tokenService;
    private final AccountLogoutRepository accountLogoutRepository;
    private final AppGoogleStateRepository appGoogleStateRepository;
    private final ResetPasswordRequestRepository resetPasswordRequestRepository;
    private final GoogleOAuthClient googleOAuthClient;


    @Override
    // Persist the failure counter even when login returns an authentication error.
    @Transactional(noRollbackFor = {AuthenticationException.class, BruteForceException.class})
    public TokenDataResponse loginByPassword(LoginPasswordRequest request) {
        if (request.getAppCode() == null || request.getAppCode().isBlank()) {
            throw new AuthenticationException("AppCode required");
        }

        // 1. Tìm App
        App app = appRepository.findByCodeAndDeletedAtIsNull(request.getAppCode())
                .orElseThrow(() -> new ResourceNotFoundException("App not found"));

        // 2. Tìm AccountAuth (username → account)
        AccountAuth accountAuth = accountAuthRepository.findByFieldTypeAndFieldValueAndDeletedAtIsNull(AuthFieldType.USERNAME, request.getUsername())
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));

        // 3. Load Account
        Account account = accountRepository.findByIdAndDeletedAtIsNull(accountAuth.getAccountId())
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));

        // 4. Check brute force lock
        if (account.getAccessDeniedUntil() != null && account.getAccessDeniedUntil().isAfter(Instant.now())) {
            throw new BruteForceException(account.getAccessDeniedUntil());
        }

        // 5. Verify password
        if (!PasswordHelper.verifyPassword(request.getPassword(), account.getSecretKey(), account.getPassword())) {
            auditor.system();
            onWrongLogin(account);
        }
        auditor.authenticated(account.getId());
        String accessToken = generateAccessToken(account, app);
        onSuccessLogin(account);

        // Clear force-logout flag nếu có (khi user login lại thành công)
        accountLogoutRepository.deleteByAccountId(account.getId());

        // 6. Create/extend session (refresh token)
        AccountSession session = accountSessionService.createOrExtend(account.getId(), app.getId());

        // 7. Return response
        TokenDataResponse response = new TokenDataResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(session.getId().toString());
        return response;
    }

    /**
     * @param input
     * @return
     */
    @Override
    @Transactional
    public TokenDataResponse refreshToken(RefreshTokenRequest input) {
        UUID sessionId;
        try {
            sessionId = UUID.fromString(input.getRefreshToken());
        } catch (IllegalArgumentException e) {
            throw new SessionInvalidException();
        }

        AccountSession session;
        try {
            session = accountSessionService.getById(sessionId);
        } catch (ResourceNotFoundException e) {
            throw new SessionInvalidException();
        }

        if (session == null || Instant.now().isAfter(session.getExpiredAt())) {
            throw new SessionInvalidException();
        }

        // Load Account & App to generate access token
        Account account = accountRepository.findByIdAndDeletedAtIsNull(session.getAccountId())
                .orElseThrow(() -> new AuthenticationException("Invalid credentials"));
        App app = appRepository.findByIdAndDeletedAtIsNull(session.getAppId())
                .orElseThrow(() -> new ResourceNotFoundException("App not found"));

        auditor.authenticated(account.getId());
        // Extend session
        session = accountSessionService.extend(session.getId());

        // Generate access token
        String accessToken = generateAccessToken(account, app);

        TokenDataResponse tokenDataResponse = new TokenDataResponse();
        tokenDataResponse.setRefreshToken(session.getId().toString());
        tokenDataResponse.setAccessToken(accessToken);
        return tokenDataResponse;
    }

    private String generateAccessToken(Account account, App app) {
        // Load AppAccess (account ↔ app relationship + role + scope)
        AppAccess access = appAccessRepository.findByAccountIdAndAppIdAndDeletedAtIsNull(account.getId(), app.getId())
                .orElseThrow(() -> new AuthenticationException("No access to this app"));

        // Resolve role + effective scope
        AppRole role = null;
        Set<String> rolePermissionCodes = new HashSet<>();

        // Load all permissions for this app (dùng cho scope resolution + mapping IDs → codes)
        List<AppPermission> allPermissions = appPermissionRepository.findAllByAppIdAndDeletedAtIsNull(app.getId());

        if (access.getRoleId() != null) {
            role = appRoleRepository.findByIdAndDeletedAtIsNull(access.getRoleId()).orElse(null);
        }
        if (role != null) {
            // Load role's permission IDs
            List<AppRolePermission> rolePermissions = appRolePermissionRepository.findAllByRoleIdAndDeletedAtIsNull(access.getRoleId());
            Set<UUID> permissionIds = new HashSet<>();
            for (AppRolePermission rp : rolePermissions) {
                permissionIds.add(rp.getPermissionId());
            }

            // Map permissionIds → permission codes (bằng cách filter allPermissions)
            for (AppPermission perm : allPermissions) {
                if (permissionIds.contains(perm.getId())) {
                    rolePermissionCodes.add(perm.getCode());
                }
            }
        }

        // Resolve effective scope: merge role permissions + scope overrides + parent-child expansion
        String effectiveScope = ScopeHelper.resolveEffectiveScope(
                access.getScope(), rolePermissionCodes, allPermissions);

        return tokenService.generateAccessToken(account, app, role, effectiveScope);
    }

    // ==================== API #33: Google Auth URL ====================

    @Override
    @Transactional
    public GoogleAuthUrlResponse getGoogleAuthUrl(GoogleAuthRequest request) {
        App app = appRepository.findByCodeAndDeletedAtIsNull(request.getAppCode())
                .orElseThrow(() -> new ResourceNotFoundException("App not found"));

        if (app.getGoogleClientId() == null || app.getGoogleClientId().isBlank()) {
            throw new AuthenticationException("App chưa cấu hình Google OAuth");
        }

        // Tạo state random để chống CSRF
        UUID state = UUID.randomUUID();

        // Lưu state vào DB (expire 10 phút)
        AppGoogleState googleState = new AppGoogleState();
        googleState.setAppId(app.getId());
        googleState.setState(state);
        googleState.setRedirectUri(request.getRedirectUri());
        googleState.setExpiredAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        auditor.system();
        appGoogleStateRepository.save(googleState);

        // Build Google OAuth URL
        String url = "https://accounts.google.com/o/oauth2/v2/auth"
                + "?client_id=" + URLEncoder.encode(app.getGoogleClientId(), StandardCharsets.UTF_8)
                + "&redirect_uri=" + URLEncoder.encode(request.getRedirectUri(), StandardCharsets.UTF_8)
                + "&response_type=code"
                + "&scope=" + URLEncoder.encode("openid email profile", StandardCharsets.UTF_8)
                + "&state=" + state.toString()
                + "&access_type=offline"
                + "&prompt=consent";

        GoogleAuthUrlResponse response = new GoogleAuthUrlResponse();
        response.setUrl(url);
        return response;
    }

    // ==================== API #30: Google Login WithAccess ====================

    @Override
    @Transactional
    public TokenDataResponse loginByGoogleWithAccess(GoogleLoginWithAccessRequest request) {
        // 1. Tìm App
        App app = appRepository.findByCodeAndDeletedAtIsNull(request.getAppCode())
                .orElseThrow(() -> new ResourceNotFoundException("App not found"));

        if (app.getGoogleClientId() == null || app.getGoogleClientSecret() == null) {
            throw new AuthenticationException("App chưa cấu hình Google OAuth");
        }

        // 2. Exchange code → user info
        GoogleOAuthClient.GoogleUserInfo userInfo = googleOAuthClient.exchangeCodeForUserInfo(
                app.getGoogleClientId(),
                app.getGoogleClientSecret(),
                request.getCode(),
                request.getRedirectUri()
        );

        // 3. Verify domain nếu có cấu hình
        if (app.getGoogleAllowedDomain() != null && !app.getGoogleAllowedDomain().isBlank()) {
            String emailDomain = userInfo.email().substring(userInfo.email().indexOf("@") + 1);
            if (!emailDomain.equalsIgnoreCase(app.getGoogleAllowedDomain())) {
                throw new AuthenticationException("Email domain không được phép: " + emailDomain);
            }
        }

        // 4. Tìm hoặc tạo Account
        Account account;
        Optional<AccountAuth> existingAuth = accountAuthRepository.findByFieldTypeAndFieldValueAndDeletedAtIsNull(
                AuthFieldType.EMAIL, userInfo.email());

        if (existingAuth.isPresent()) {
            account = accountRepository.findByIdAndDeletedAtIsNull(existingAuth.get().getAccountId())
                    .orElseThrow(() -> new AuthenticationException("Account not found"));
        } else {
            // Tạo account mới (không có password — chỉ login qua Google)
            account = new Account();
            account.setName(userInfo.name() != null ? userInfo.name() : userInfo.email());
            account.setAvatarUrl(userInfo.picture());
            account.setSecretKey(RandomHelper.generateSecretKey());
            auditor.system();
            account = accountRepository.save(account);

            // Tạo AccountAuth (EMAIL)
            AccountAuth auth = new AccountAuth();
            auth.setAccountId(account.getId());
            auth.setFieldType(AuthFieldType.EMAIL);
            auth.setFieldValue(userInfo.email());
            accountAuthRepository.save(auth);
        }

        auditor.authenticated(account.getId());
        // 5. Tìm hoặc tạo AppAccess
        Optional<AppAccess> existingAccess = appAccessRepository.findByAccountIdAndAppIdAndDeletedAtIsNull(account.getId(), app.getId());
        if (existingAccess.isEmpty()) {
            AppAccess newAccess = new AppAccess();
            newAccess.setAccountId(account.getId());
            newAccess.setAppId(app.getId());
            newAccess.setScope(request.getScope() != null ? request.getScope() : "");

            // Resolve role nếu có
            if (request.getRoleCode() != null && !request.getRoleCode().isBlank()) {
                AppRole role = appRoleRepository.findByCodeAndAppIdAndDeletedAtIsNull(request.getRoleCode(), app.getId())
                        .orElse(null);
                if (role != null) {
                    newAccess.setRoleId(role.getId());
                }
            }

            appAccessRepository.save(newAccess);
        }

        // 6. Clear force-logout flag
        accountLogoutRepository.deleteByAccountId(account.getId());

        // 7. Create session + generate token
        AccountSession session = accountSessionService.createOrExtend(account.getId(), app.getId());
        String accessToken = generateAccessToken(account, app);

        TokenDataResponse response = new TokenDataResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(session.getId().toString());
        return response;
    }

    // ==================== API #36: Create Reset Password Request ====================

    @Override
    @Transactional
    public ResetPasswordDataResponse createResetPasswordRequest(CreateResetPasswordRequest request) {
        App app = appRepository.findByCodeAndDeletedAtIsNull(request.getAppCode())
                .orElseThrow(() -> new ResourceNotFoundException("App not found"));

        // Tìm account qua email
        AccountAuth accountAuth = accountAuthRepository.findByFieldTypeAndFieldValueAndDeletedAtIsNull(
                AuthFieldType.EMAIL, request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Account with this email not found"));

        // Tạo reset password request (expire 30 phút)
        ResetPasswordRequest resetRequest = new ResetPasswordRequest();
        resetRequest.setAppId(app.getId());
        resetRequest.setAccountId(accountAuth.getAccountId());
        resetRequest.setExpiredAt(Instant.now().plus(30, ChronoUnit.MINUTES));

        ResetPasswordRequest saved = resetPasswordRequestRepository.save(resetRequest);

        ResetPasswordDataResponse response = new ResetPasswordDataResponse();
        response.setId(saved.getId());
        return response;
    }

    // ==================== API #37: Execute Reset Password ====================

    @Override
    @Transactional
    public void executeResetPassword(ExecuteResetPasswordRequest request) {
        ResetPasswordRequest resetRequest = resetPasswordRequestRepository.findByIdAndDeletedAtIsNull(request.getRequestId())
                .orElseThrow(() -> new ResourceNotFoundException("Reset password request not found"));

        // Check hết hạn
        if (Instant.now().isAfter(resetRequest.getExpiredAt())) {
            resetPasswordRequestRepository.deleteById(resetRequest.getId());
            throw new AuthenticationException("Reset password request đã hết hạn");
        }

        // Load account
        Account account = accountRepository.findByIdAndDeletedAtIsNull(resetRequest.getAccountId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

        // Hash và set password mới
        account.setPassword(PasswordHelper.hashPassword(request.getNewPassword(), account.getSecretKey()));
        accountRepository.save(account);

        // Xóa request (one-time use)
        resetPasswordRequestRepository.deleteById(resetRequest.getId());
    }

    private void onWrongLogin(Account account) {
        int maxAllowed = settingRepository.getIntValueOrDefault(SettingCode.MAX_WRONG_LOGIN_ALLOWED);
        int waitMinute = settingRepository.getIntValueOrDefault(SettingCode.WAIT_MINUTE_PER_WRONG_LOGIN);

        int wrongCount = account.getWrongLoginCount() + 1;
        Instant accessDeniedUntil = null;

        if (wrongCount >= maxAllowed && waitMinute > 0) {
            int lockMinutes = (wrongCount - maxAllowed + 1) * waitMinute;
            accessDeniedUntil = Instant.now().plus(lockMinutes, ChronoUnit.MINUTES);
        }

        account.setWrongLoginCount(wrongCount);
        account.setAccessDeniedUntil(accessDeniedUntil);

        if (accessDeniedUntil != null) {
            throw new BruteForceException(accessDeniedUntil);
        } else {
            throw new AuthenticationException("Invalid credentials");
        }
    }

    private void onSuccessLogin(Account account) {
        account.setWrongLoginCount(0);
        account.setAccessDeniedUntil(null);
    }
}
