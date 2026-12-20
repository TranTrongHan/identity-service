package com.luketran.identity.exception;

import error.ErrorCode;

public enum IdentityErrorCode implements ErrorCode {
    AUTHENTICATION_FAILED("Invalid credentials"),
    ACCESS_DENIED("Access denied"),
    RESOURCE_NOT_FOUND("Resource not found"),
    SESSION_INVALID("Session is invalid or has expired");

    private final String message;

    IdentityErrorCode(String message) {
        this.message = message;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public String message() {
        return message;
    }

    ErrorCode withMessage(String message) {
        return new CustomMessage(code(), message);
    }

    private record CustomMessage(String code, String message) implements ErrorCode {}
}
