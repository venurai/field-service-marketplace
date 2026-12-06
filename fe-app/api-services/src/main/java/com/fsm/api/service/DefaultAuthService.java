package com.fsm.api.service;

import com.fsm.api.common.UnauthorizedException;
import com.fsm.api.common.ProblemResponse.FieldViolation;
import com.fsm.api.common.ValidationFailedException;
import com.fsm.api.dto.AuthTokenView;
import com.fsm.api.dto.LoginCommand;
import com.fsm.api.dto.RegisterCommand;
import com.fsm.api.dto.UserView;
import com.fsm.api.entity.UserAccount;
import com.fsm.api.entity.UserRole;
import com.fsm.api.entity.UserStatus;
import com.fsm.api.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class DefaultAuthService implements AuthService {

    static final int PASSWORD_MIN_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes, so longer passwords are rejected instead of truncated. */
    static final int PASSWORD_MAX_BYTES = 72;
    static final int EMAIL_MAX_LENGTH = 255;
    static final String INVALID_LOGIN_MESSAGE = "Invalid email or password.";
    static final String AUTHENTICATION_REQUIRED_MESSAGE = "Authentication is required.";

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String BEARER = "Bearer";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final Clock clock;
    /** Checked against when the email is unknown, so unknown and known emails take similar time. */
    private final String dummyHash;

    public DefaultAuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService, Clock clock) {
        this.users = Objects.requireNonNull(users, "users");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder");
        this.jwtService = Objects.requireNonNull(jwtService, "jwtService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.dummyHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Override
    @Transactional
    public UserView register(RegisterCommand command) {
        Objects.requireNonNull(command, "command");
        String email = normalizeEmail(command.email());
        String password = command.password();

        List<FieldViolation> errors = new ArrayList<>();
        validateEmail(email, errors);
        validatePassword(password, errors);
        validateRegistrationRole(command.role(), errors);
        if (!errors.isEmpty()) {
            throw new ValidationFailedException(errors);
        }

        if (users.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        UserAccount account = new UserAccount(
                email,
                passwordEncoder.encode(password),
                command.role(),
                UserStatus.ACTIVE,
                clock.instant());
        UserAccount saved;
        try {
            saved = users.saveAndFlush(account);
        } catch (DataIntegrityViolationException duplicateRace) {
            // Two registrations for the same email can both pass existsByEmail. The unique key decides.
            throw new EmailAlreadyRegisteredException();
        }
        return toView(saved, saved.getRole());
    }

    @Override
    @Transactional(readOnly = true)
    public AuthTokenView login(LoginCommand command) {
        Objects.requireNonNull(command, "command");
        String email = normalizeEmail(command.email());
        String password = command.password();

        List<FieldViolation> errors = new ArrayList<>();
        if (email == null || email.isEmpty()) {
            errors.add(new FieldViolation("email", "email is required"));
        }
        if (password == null || password.isEmpty()) {
            errors.add(new FieldViolation("password", "password is required"));
        }
        if (!errors.isEmpty()) {
            throw new ValidationFailedException(errors);
        }

        Optional<UserAccount> found = users.findByEmail(email);
        String hashToCheck = found.map(UserAccount::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = passwordMatches(password, hashToCheck);

        // One generic failure for unknown email, wrong password and disabled account.
        if (found.isEmpty() || !passwordMatches || found.get().getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException(INVALID_LOGIN_MESSAGE);
        }
        UserAccount account = found.get();
        String token = jwtService.issueAccessToken(account.getId(), account.getRole());
        return new AuthTokenView(token, BEARER, JwtService.ACCESS_TOKEN_LIFETIME.toSeconds());
    }

    @Override
    @Transactional(readOnly = true)
    public UserView currentUser(String subject, String roleClaim) {
        long userId = parseSubject(subject);
        UserRole role = parseRoleClaim(roleClaim);
        UserAccount account = users.findById(userId)
                .orElseThrow(() -> new UnauthorizedException(AUTHENTICATION_REQUIRED_MESSAGE));
        return toView(account, role);
    }

    private static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private static void validateEmail(String email, List<FieldViolation> errors) {
        if (email == null || email.isEmpty()) {
            errors.add(new FieldViolation("email", "email is required"));
        } else if (email.length() > EMAIL_MAX_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
            errors.add(new FieldViolation("email", "email must be a valid address of at most "
                    + EMAIL_MAX_LENGTH + " characters"));
        }
    }

    private static void validatePassword(String password, List<FieldViolation> errors) {
        if (password == null || password.isEmpty()) {
            errors.add(new FieldViolation("password", "password is required"));
        } else if (password.length() < PASSWORD_MIN_LENGTH) {
            errors.add(new FieldViolation("password", "password must be at least "
                    + PASSWORD_MIN_LENGTH + " characters"));
        } else if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            errors.add(new FieldViolation("password", "password must be at most "
                    + PASSWORD_MAX_BYTES + " bytes"));
        }
    }

    private static void validateRegistrationRole(UserRole role, List<FieldViolation> errors) {
        if (role == null) {
            errors.add(new FieldViolation("role", "role is required"));
        } else if (role != UserRole.BUSINESS && role != UserRole.ENGINEER) {
            errors.add(new FieldViolation("role", "role must be BUSINESS or ENGINEER"));
        }
    }

    private boolean passwordMatches(String rawPassword, String hash) {
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            // Such a password can never match a hash made by this service. Skip the encoder.
            return false;
        }
        return passwordEncoder.matches(rawPassword, hash);
    }

    private static long parseSubject(String subject) {
        if (subject == null) {
            throw new UnauthorizedException(AUTHENTICATION_REQUIRED_MESSAGE);
        }
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException malformed) {
            throw new UnauthorizedException(AUTHENTICATION_REQUIRED_MESSAGE);
        }
    }

    private static UserRole parseRoleClaim(String roleClaim) {
        if (roleClaim == null) {
            throw new UnauthorizedException(AUTHENTICATION_REQUIRED_MESSAGE);
        }
        try {
            return UserRole.valueOf(roleClaim);
        } catch (IllegalArgumentException unknownRole) {
            throw new UnauthorizedException(AUTHENTICATION_REQUIRED_MESSAGE);
        }
    }

    private static UserView toView(UserAccount account, UserRole role) {
        return new UserView(account.getId(), account.getEmail(), role, account.getCreatedAt());
    }
}
