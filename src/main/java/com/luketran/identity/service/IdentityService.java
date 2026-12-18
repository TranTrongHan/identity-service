package com.luketran.identity.service;

import com.luketran.identity.dto.request.*;
import com.luketran.identity.dto.response.GoogleAuthUrlResponse;
import com.luketran.identity.dto.response.ResetPasswordDataResponse;
import com.luketran.identity.dto.response.TokenDataResponse;

public interface IdentityService {
    TokenDataResponse loginByPassword(LoginPasswordRequest request);

    TokenDataResponse refreshToken(RefreshTokenRequest request);

    GoogleAuthUrlResponse getGoogleAuthUrl(GoogleAuthRequest request);

    TokenDataResponse loginByGoogleWithAccess(GoogleLoginWithAccessRequest request);

    ResetPasswordDataResponse createResetPasswordRequest(CreateResetPasswordRequest request);

    void executeResetPassword(ExecuteResetPasswordRequest request);
}
