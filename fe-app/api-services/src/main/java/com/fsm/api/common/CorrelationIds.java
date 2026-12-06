package com.fsm.api.common;

import jakarta.servlet.http.HttpServletRequest;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Correlation id for error bodies. Uses the X-Correlation-Id request header when it is a short,
 * safe token. Otherwise generates a UUID. The restricted charset keeps client input out of logs
 * and bodies in unexpected shapes.
 */
public final class CorrelationIds {

    public static final String HEADER = "X-Correlation-Id";

    private static final Pattern SAFE_VALUE = Pattern.compile("[A-Za-z0-9._-]{1,128}");

    private CorrelationIds() {
    }

    public static String resolve(HttpServletRequest request) {
        String supplied = request == null ? null : request.getHeader(HEADER);
        if (supplied != null && SAFE_VALUE.matcher(supplied).matches()) {
            return supplied;
        }
        return UUID.randomUUID().toString();
    }
}
