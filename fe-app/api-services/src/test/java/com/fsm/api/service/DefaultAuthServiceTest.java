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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DefaultAuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:15:30Z");
    private static final String PASSWORD = "Password123";
    private static final String HASHED = "hashed-password";
    private static final String DUMMY_HASH = "dummy-hash";
    private static final String INVALID_LOGIN = "Invalid email or password.";

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private DefaultAuthService service;

    @BeforeEach
    void setUp() {
        // Stubbed first so the constructor's dummy hash is DUMMY_HASH. Specific stubs below override it.
        when(passwordEncoder.encode(anyString())).thenReturn(DUMMY_HASH);
        service = new DefaultAuthService(users, passwordEncoder, jwtService, clock);
    }

    @Test
    void registerSavesLowercasedEmailHashedPasswordActiveStatusAndClockTimestamps() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASHED);
        when(users.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserView created = service.register(new RegisterCommand(" User@Example.COM ", PASSWORD, UserRole.BUSINESS));

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).saveAndFlush(saved.capture());
        UserAccount account = saved.getValue();
        assertThat(account.getEmail()).isEqualTo("user@example.com");
        assertThat(account.getPasswordHash()).isEqualTo(HASHED);
        assertThat(account.getRole()).isEqualTo(UserRole.BUSINESS);
        assertThat(account.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(account.getCreatedAt()).isEqualTo(NOW);
        assertThat(account.getUpdatedAt()).isEqualTo(NOW);

        assertThat(created.email()).isEqualTo("user@example.com");
        assertThat(created.role()).isEqualTo(UserRole.BUSINESS);
        assertThat(created.createdAt()).isEqualTo(NOW);
    }

    @Test
    void registerAllowsEngineerRole() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASHED);
        when(users.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserView created = service.register(new RegisterCommand("eng@example.com", PASSWORD, UserRole.ENGINEER));

        assertThat(created.role()).isEqualTo(UserRole.ENGINEER);
    }

    @Test
    void registerRejectsAdminRoleWithoutTouchingRepository() {
        assertThatThrownBy(() -> service.register(new RegisterCommand("admin@example.com", PASSWORD, UserRole.ADMIN)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("role"));
        verifyNoInteractions(users);
    }

    @Test
    void registerRejectsMissingRole() {
        assertThatThrownBy(() -> service.register(new RegisterCommand("user@example.com", PASSWORD, null)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("role"));
    }

    @Test
    void registerRejectsMalformedOrMissingEmail() {
        assertThatThrownBy(() -> service.register(new RegisterCommand("not-an-email", PASSWORD, UserRole.BUSINESS)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("email"));
        assertThatThrownBy(() -> service.register(new RegisterCommand(null, PASSWORD, UserRole.BUSINESS)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("email"));
        verifyNoInteractions(users);
    }

    @Test
    void registerRejectsPasswordShorterThanEightCharacters() {
        assertThatThrownBy(() -> service.register(new RegisterCommand("user@example.com", "short7", UserRole.BUSINESS)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("password"));
    }

    @Test
    void registerRejectsPasswordLongerThanBcryptLimitInBytes() {
        // 37 characters, 74 UTF-8 bytes: above the 72-byte BCrypt limit even though the length is under 72.
        String password = "é".repeat(37);

        assertThatThrownBy(() -> service.register(new RegisterCommand("user@example.com", password, UserRole.BUSINESS)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("password"));
        verifyNoInteractions(users);
    }

    @Test
    void registerReportsAllInvalidFieldsTogether() {
        assertThatThrownBy(() -> service.register(new RegisterCommand("bad", "x", UserRole.ADMIN)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex))
                        .containsExactlyInAnyOrder("email", "password", "role"));
    }

    @Test
    void registerRejectsDuplicateEmailWithoutSaving() {
        when(users.existsByEmail("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterCommand("Taken@Example.com", PASSWORD, UserRole.BUSINESS)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
        verify(users, never()).saveAndFlush(any(UserAccount.class));
    }

    @Test
    void registerMapsUniqueKeyRaceToDuplicateEmail() {
        when(passwordEncoder.encode(PASSWORD)).thenReturn(HASHED);
        when(users.saveAndFlush(any(UserAccount.class)))
                .thenThrow(new DataIntegrityViolationException("uq_users_email"));

        assertThatThrownBy(() -> service.register(new RegisterCommand("race@example.com", PASSWORD, UserRole.BUSINESS)))
                .isInstanceOf(EmailAlreadyRegisteredException.class);
    }

    @Test
    void loginReturnsBearerTokenWithThirtyMinuteLifetime() {
        UserAccount account = activeAccount(UserRole.ENGINEER);
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(account));
        when(passwordEncoder.matches(PASSWORD, HASHED)).thenReturn(true);
        when(jwtService.issueAccessToken(7L, UserRole.ENGINEER)).thenReturn("jwt-token");

        AuthTokenView token = service.login(new LoginCommand(" User@Example.com ", PASSWORD));

        assertThat(token.accessToken()).isEqualTo("jwt-token");
        assertThat(token.tokenType()).isEqualTo("Bearer");
        assertThat(token.expiresIn()).isEqualTo(1800L);
        verify(users).findByEmail("user@example.com");
    }

    @Test
    void loginWithWrongPasswordReturnsGenericUnauthorizedAndIssuesNoToken() {
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(activeAccount(UserRole.BUSINESS)));
        when(passwordEncoder.matches("wrong-password", HASHED)).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginCommand("user@example.com", "wrong-password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(INVALID_LOGIN);
        verify(jwtService, never()).issueAccessToken(anyLong(), any(UserRole.class));
    }

    @Test
    void loginWithUnknownEmailReturnsSameUnauthorizedAndChecksADummyHash() {
        when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginCommand("nobody@example.com", PASSWORD)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(INVALID_LOGIN);
        verify(passwordEncoder).matches(PASSWORD, DUMMY_HASH);
        verify(jwtService, never()).issueAccessToken(anyLong(), any(UserRole.class));
    }

    @Test
    void loginForDisabledAccountReturnsSameUnauthorizedEvenWithCorrectPassword() {
        UserAccount disabled = account(UserStatus.DISABLED, UserRole.BUSINESS);
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(disabled));
        when(passwordEncoder.matches(PASSWORD, HASHED)).thenReturn(true);

        assertThatThrownBy(() -> service.login(new LoginCommand("user@example.com", PASSWORD)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(INVALID_LOGIN);
        verify(jwtService, never()).issueAccessToken(anyLong(), any(UserRole.class));
    }

    @Test
    void loginWithPasswordOverBcryptLimitFailsWithoutCallingEncoder() {
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(activeAccount(UserRole.BUSINESS)));

        assertThatThrownBy(() -> service.login(new LoginCommand("user@example.com", "x".repeat(73))))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage(INVALID_LOGIN);
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void loginRejectsMissingEmailOrPassword() {
        assertThatThrownBy(() -> service.login(new LoginCommand(null, PASSWORD)))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("email"));
        assertThatThrownBy(() -> service.login(new LoginCommand("user@example.com", "")))
                .isInstanceOf(ValidationFailedException.class)
                .satisfies(ex -> assertThat(fields((ValidationFailedException) ex)).containsExactly("password"));
        verifyNoInteractions(users);
    }

    @Test
    void currentUserReturnsAccountWithRoleTakenFromTokenClaim() {
        UserAccount account = activeAccount(UserRole.ENGINEER);
        when(users.findById(7L)).thenReturn(Optional.of(account));

        UserView me = service.currentUser("7", "BUSINESS");

        assertThat(me.id()).isEqualTo(7L);
        assertThat(me.email()).isEqualTo("user@example.com");
        assertThat(me.role()).isEqualTo(UserRole.BUSINESS);
        assertThat(me.createdAt()).isEqualTo(NOW);
    }

    @Test
    void currentUserRejectsMalformedSubject() {
        assertThatThrownBy(() -> service.currentUser("abc", "BUSINESS")).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.currentUser(null, "BUSINESS")).isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(users);
    }

    @Test
    void currentUserRejectsUnknownRoleClaim() {
        assertThatThrownBy(() -> service.currentUser("7", "SUPERUSER")).isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.currentUser("7", null)).isInstanceOf(UnauthorizedException.class);
        verifyNoInteractions(users);
    }

    @Test
    void currentUserRejectsAccountThatNoLongerExists() {
        when(users.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.currentUser("9", "BUSINESS")).isInstanceOf(UnauthorizedException.class);
    }

    private static UserAccount activeAccount(UserRole role) {
        return account(UserStatus.ACTIVE, role);
    }

    private static UserAccount account(UserStatus status, UserRole role) {
        UserAccount account = new UserAccount("user@example.com", HASHED, role, status, NOW);
        ReflectionTestUtils.setField(account, "id", 7L);
        return account;
    }

    private static List<String> fields(ValidationFailedException ex) {
        return ex.getFieldErrors().stream().map(FieldViolation::field).toList();
    }
}
