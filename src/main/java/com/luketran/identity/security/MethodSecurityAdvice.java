package com.luketran.identity.security;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MethodSecurityAdvice {

    // Let ExceptionTranslationFilter handle method security before Hantran's MVC fallback.
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void propagate(RuntimeException exception) {
        throw exception;
    }
}
