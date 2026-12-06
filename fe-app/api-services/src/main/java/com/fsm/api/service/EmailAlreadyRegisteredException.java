package com.fsm.api.service;

/** Thrown when registering an email that already has an account. Mapped to 409 EMAIL_ALREADY_REGISTERED. */
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("An account with this email already exists.");
    }
}
