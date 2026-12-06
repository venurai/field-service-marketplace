package com.fsm.api.config;

import java.security.SecureRandom;
import java.util.Base64;

/**
 * Throwaway JWT signing secret generated at runtime for tests. It is never written to a file.
 * Tests must not hard-code a secret value.
 */
public final class TestJwtSecret {

    private static final String VALUE = generate();

    private TestJwtSecret() {
    }

    public static String value() {
        return VALUE;
    }

    private static String generate() {
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
