package com.fsm.api.controller;

import com.fsm.api.common.CorrelationIds;
import com.fsm.api.common.ProblemResponse;
import com.fsm.api.common.UnauthorizedException;
import com.fsm.api.common.ValidationFailedException;
import com.fsm.api.service.EmailAlreadyRegisteredException;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Maps exceptions raised by controllers and services to the one problem body.
 * Spring Security errors (401, 403 from the filter chain) are written in SecurityConfig instead.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ValidationFailedException.class)
    public ResponseEntity<ProblemResponse> handleValidation(ValidationFailedException ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request is invalid.",
                request, ex.getFieldErrors());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemResponse> handleUnreadableBody(HttpMessageNotReadableException ex,
                                                                HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                "Request body is missing or malformed.", request);
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<ProblemResponse> handleDuplicateEmail(EmailAlreadyRegisteredException ex,
                                                                HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED", ex.getMessage(), request);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ProblemResponse> handleUnauthorized(UnauthorizedException ex, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(ProblemResponse.of("UNAUTHORIZED", ex.getMessage(), CorrelationIds.resolve(request)));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "FORBIDDEN",
                "You do not have permission to perform this action.", request);
    }

    /**
     * Spring's own 4xx errors (for example unknown path or wrong HTTP method) keep their status.
     * Anything else is a 500 with no internal details in the body.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        String correlationId = CorrelationIds.resolve(request);
        if (ex instanceof ErrorResponse errorResponse) {
            HttpStatusCode statusCode = errorResponse.getStatusCode();
            HttpStatus status = HttpStatus.resolve(statusCode.value());
            if (status != null && statusCode.is4xxClientError()) {
                return problem(status, status.name(), status.getReasonPhrase(), correlationId, List.of());
            }
        }
        log.error("Unhandled error for correlationId={}", correlationId, ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "An unexpected error occurred.", correlationId, List.of());
    }

    private static ResponseEntity<ProblemResponse> problem(HttpStatus status, String code, String message,
                                                           HttpServletRequest request) {
        return problem(status, code, message, CorrelationIds.resolve(request), List.of());
    }

    private static ResponseEntity<ProblemResponse> problem(HttpStatus status, String code, String message,
                                                           HttpServletRequest request,
                                                           List<ProblemResponse.FieldViolation> fieldErrors) {
        return problem(status, code, message, CorrelationIds.resolve(request), fieldErrors);
    }

    private static ResponseEntity<ProblemResponse> problem(HttpStatus status, String code, String message,
                                                           String correlationId,
                                                           List<ProblemResponse.FieldViolation> fieldErrors) {
        return ResponseEntity.status(status)
                .body(ProblemResponse.of(code, message, correlationId, fieldErrors));
    }
}
