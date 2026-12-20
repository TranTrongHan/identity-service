package com.luketran.identity.exception;

import error.BaseException;

public class AuthenticationException extends BaseException {

    public AuthenticationException(String message) {
        super(IdentityErrorCode.AUTHENTICATION_FAILED.withMessage(message), 401);
    }
}
