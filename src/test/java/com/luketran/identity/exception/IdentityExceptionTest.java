package com.luketran.identity.exception;

import error.BaseException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class IdentityExceptionTest {

    @ParameterizedTest
    @MethodSource("businessErrors")
    void exposesStatusCodeAndMessageToHantran(BaseException exception, int status, String code, String message) {
        assertThat(exception.getHttpStatus()).isEqualTo(status);
        assertThat(exception.getErrorCode().code()).isEqualTo(code);
        assertThat(exception.getErrorCode().message()).isEqualTo(message);
        assertThat(exception).hasMessage(message);
    }

    static Stream<Arguments> businessErrors() {
        return Stream.of(
                arguments(new AuthenticationException("No access to this app"), 401,
                        "AUTHENTICATION_FAILED", "No access to this app"),
                arguments(new AccessDeniedException(), 403, "ACCESS_DENIED", "Access denied"),
                arguments(new AccessDeniedException("Forbidden"), 403, "ACCESS_DENIED", "Forbidden"),
                arguments(new ResourceNotFoundException("App not found"), 404, "RESOURCE_NOT_FOUND", "App not found"),
                arguments(new ResourceNotFoundException("App", 42), 404, "RESOURCE_NOT_FOUND", "App not found with id: 42"),
                arguments(new SessionInvalidException(), 401, "SESSION_INVALID", "Session is invalid or has expired"),
                arguments(new SessionInvalidException("Expired"), 401, "SESSION_INVALID", "Expired")
        );
    }
}
