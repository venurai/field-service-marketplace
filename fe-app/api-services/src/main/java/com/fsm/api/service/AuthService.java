package com.fsm.api.service;

import com.fsm.api.dto.AuthTokenView;
import com.fsm.api.dto.LoginCommand;
import com.fsm.api.dto.RegisterCommand;
import com.fsm.api.dto.UserView;

/** Public service interface for identity. Other domains depend on this, never on UserRepository. */
public interface AuthService {

    /**
     * Creates an ACTIVE BUSINESS or ENGINEER account and returns it without a token.
     * Throws ValidationFailedException for invalid input and EmailAlreadyRegisteredException for a duplicate email.
     */
    UserView register(RegisterCommand command);

    /**
     * Returns an access token for valid credentials on an ACTIVE account.
     * Throws UnauthorizedException with one generic message for any credential or status failure.
     */
    AuthTokenView login(LoginCommand command);

    /**
     * Returns the account for the token subject. The role is taken from the token's role claim.
     * Throws UnauthorizedException when the subject or role is malformed, or the account no longer exists.
     */
    UserView currentUser(String subject, String roleClaim);
}
