package com.luketran.identity.exception;

import error.BaseException;

public class ResourceNotFoundException extends BaseException {

    public ResourceNotFoundException(String resource, Object id) {
        this(resource + " not found with id: " + id);
    }

    public ResourceNotFoundException(String message) {
        super(IdentityErrorCode.RESOURCE_NOT_FOUND.withMessage(message), 404);
    }
}
