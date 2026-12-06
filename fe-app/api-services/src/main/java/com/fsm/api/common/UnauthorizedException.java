package com.fsm.api.common;

/**
 * Thrown when the caller cannot be authenticated. Mapped to 401 UNAUTHORIZED with WWW-Authenticate: Bearer.
 * Login failures use one message so that the response never reveals whether an email exists.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
