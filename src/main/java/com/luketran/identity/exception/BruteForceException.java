package com.luketran.identity.exception;

import java.time.Instant;

public class BruteForceException extends RuntimeException {

    private final Instant lockedUntil;

    public BruteForceException(Instant lockedUntil) {
        super("Account locked due to too many failed login attempts. Try again after: " + lockedUntil);
        this.lockedUntil = lockedUntil;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }
}
