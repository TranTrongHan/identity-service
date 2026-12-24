package com.luketran.identity.security;

import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

public final class SigningKeyPolicy {
    private static final int MIN_KEY_BYTES = 64;

    private SigningKeyPolicy() {
    }

    public static boolean hasMinimumLength(String value) {
        return hasMinimumLength(utf8Bytes(value));
    }

    private static byte[] utf8Bytes(String value) {
        return value == null ? new byte[0] : value.getBytes(StandardCharsets.UTF_8);
    }

    private static boolean hasMinimumLength(byte[] bytes) {
        return bytes.length >= MIN_KEY_BYTES;
    }

    public static SecretKey requireSigningKey(String value) {
        byte[] bytes = utf8Bytes(value);
        if (!hasMinimumLength(bytes) || value.isBlank()) {
            throw new IllegalStateException("Invalid HS512 signing key configuration");
        }
        return Keys.hmacShaKeyFor(bytes);
    }
}
