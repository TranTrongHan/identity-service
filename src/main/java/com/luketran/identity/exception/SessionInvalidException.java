package com.luketran.identity.exception;

import error.BaseException;

public class SessionInvalidException extends BaseException {

    public SessionInvalidException() {
        super(IdentityErrorCode.SESSION_INVALID, 401);
    }

    public SessionInvalidException(String message) {
        super(IdentityErrorCode.SESSION_INVALID.withMessage(message), 401);
    }
}
