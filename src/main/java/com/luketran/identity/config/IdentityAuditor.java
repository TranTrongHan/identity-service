package com.luketran.identity.config;

import lombok.RequiredArgsConstructor;
import org.hantran.boot.security.currentuser.CurrentUserProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IdentityAuditor implements AuditorAware<String> {
    private final CurrentUserProvider currentUserProvider;

    private static final class TransactionActor {
        private String value;
    }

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
        // Rebinding would restore the previous actor after completion (e.g. SYSTEM on Google login).
        if (TransactionSynchronizationManager.getResource(IdentityAuditor.class) instanceof TransactionActor current) {
            current.value = actor;
            return;
        }
        TransactionActor current = new TransactionActor();
        current.value = actor;
        TransactionSynchronizationManager.bindSynchronizedResource(IdentityAuditor.class, current);
    }

    @Override
    public Optional<String> getCurrentAuditor() {
        if (TransactionSynchronizationManager.getResource(IdentityAuditor.class) instanceof TransactionActor current) {
            return Optional.of(current.value);
        }
        return currentUserProvider.getCurrentUser()
                .map(user -> UUID.fromString(user.accountId()).toString());
    }
}
