package com.fsm.api.common;

import java.util.List;

/**
 * The one error body used by every endpoint. Written by the exception handler and by the
 * Spring Security entry point and access denied handler.
 */
public record ProblemResponse(
        String code,
        String message,
        String correlationId,
        List<FieldViolation> fieldErrors) {

    public ProblemResponse {
        fieldErrors = fieldErrors == null ? List.of() : List.copyOf(fieldErrors);
    }

    public static ProblemResponse of(String code, String message, String correlationId) {
        return new ProblemResponse(code, message, correlationId, List.of());
    }

    public static ProblemResponse of(String code, String message, String correlationId,
                                     List<FieldViolation> fieldErrors) {
        return new ProblemResponse(code, message, correlationId, fieldErrors);
    }

    public record FieldViolation(String field, String message) {
    }
}
