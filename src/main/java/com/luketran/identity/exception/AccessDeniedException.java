package com.luketran.identity.exception;

import error.BaseException;

public class AccessDeniedException extends BaseException {

    public AccessDeniedException(String message) {
        super(IdentityErrorCode.ACCESS_DENIED.withMessage(message), 403);
    }

    public AccessDeniedException() {
        super(IdentityErrorCode.ACCESS_DENIED, 403);
    }
}
