package com.luketran.identity;

import com.luketran.identity.config.SetupProperties;
import com.luketran.identity.exception.AccessDeniedException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SetupPropertiesTest {
    @Test
    void disabledEvenWithMatchingSecretAndFutureDeadline() {
        var setup = new SetupProperties();
        setup.setExpiresAt(Instant.MAX);
        setup.setSecret("test");
        assertThatThrownBy(() -> setup.check("test")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void requiresBothSecretAndFutureDeadline() {
        var setup = new SetupProperties();
        setup.setEnabled(true);
        setup.setExpiresAt(Instant.MAX);
        assertThatThrownBy(() -> setup.check("test")).isInstanceOf(AccessDeniedException.class);
        setup.setSecret("test");
        setup.setExpiresAt(null);
        assertThatThrownBy(() -> setup.check("test")).isInstanceOf(AccessDeniedException.class);
        setup.setExpiresAt(Instant.EPOCH);
        assertThatThrownBy(() -> setup.check("test")).isInstanceOf(AccessDeniedException.class);
    }
}
