package com.fsm.api.common;

import java.util.List;

/** Thrown when input is invalid. Mapped to 400 VALIDATION_FAILED with one entry per invalid field. */
public class ValidationFailedException extends RuntimeException {

    private final List<ProblemResponse.FieldViolation> fieldErrors;

    public ValidationFailedException(List<ProblemResponse.FieldViolation> fieldErrors) {
        super("Request is invalid.");
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public List<ProblemResponse.FieldViolation> getFieldErrors() {
        return fieldErrors;
    }
}
