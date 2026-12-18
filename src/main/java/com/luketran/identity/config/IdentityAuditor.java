package com.luketran.identity.config;

import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;
import java.util.UUID;

@Component
public class IdentityAuditor implements AuditorAware<String> {
    public void bootstrap() {
        bind("BOOTSTRAP");
    }

    public void system() {
        bind("SYSTEM");
    }

    public void authenticated(UUID accountId) {
        bind(accountId.toString());
    }

    private void bind(String actor) {
        // Spring keeps this resource through Hibernate's commit flush and removes it on completion.
        TransactionSynchronizationManager.bindSynchronizedResource(IdentityAuditor.class, actor);
    }

    @Override
    public Optional<String> getCurrentAuditor() {
        if (TransactionSynchronizationManager.getResource(IdentityAuditor.class) instanceof String actor) {
            return Optional.of(actor);
        }
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(authentication.getName()).toString());
    }
}
