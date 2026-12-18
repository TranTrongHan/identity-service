package com.luketran.identity.config;

import com.luketran.identity.exception.AccessDeniedException;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.time.Instant;

import static java.nio.charset.StandardCharsets.UTF_8;

@Component
@Setter
@ConfigurationProperties("identity.setup")
public class SetupProperties {
    private boolean enabled;
    private String secret;
    private Instant expiresAt;

    public void check(String supplied) {
        if (!enabled || expiresAt == null || !Instant.now().isBefore(expiresAt)
                || secret == null || secret.isBlank() || supplied == null
                || !MessageDigest.isEqual(secret.getBytes(UTF_8), supplied.getBytes(UTF_8))) {
            throw new AccessDeniedException();
        }
    }
}
