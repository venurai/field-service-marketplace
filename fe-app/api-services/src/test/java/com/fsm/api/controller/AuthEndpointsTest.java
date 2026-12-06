package com.fsm.api.controller;

import com.fsm.api.common.CorrelationIds;
import com.fsm.api.config.ClockConfig;
import com.fsm.api.config.SecurityConfig;
import com.fsm.api.config.TestJwtSecret;
import com.fsm.api.entity.UserAccount;
import com.fsm.api.entity.UserRole;
import com.fsm.api.entity.UserStatus;
import com.fsm.api.repository.UserRepository;
import com.fsm.api.service.DefaultAuthService;
import com.fsm.api.service.JwtService;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Register and login over HTTP, with the real DefaultAuthService and BCrypt. Only the repository is mocked.
 */
@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, ClockConfig.class, JwtService.class, DefaultAuthService.class})
class AuthEndpointsTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:15:30Z");
    private static final String PASSWORD = "Password123";
    private static final String GENERIC_LOGIN_MESSAGE = "Invalid email or password.";

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("fsm.jwt.secret", TestJwtSecret::value);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private UserRepository users;

    @Test
    void registerReturns201WithUserViewAndStoresBcryptHashOfLowercasedEmail() throws Exception {
        when(users.saveAndFlush(any(UserAccount.class))).thenAnswer(invocation -> {
            UserAccount saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 11L);
            return saved;
        });

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"Biz@Example.com\",\"password\":\"" + PASSWORD + "\",\"role\":\"BUSINESS\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(11))
                .andExpect(jsonPath("$.email").value("biz@example.com"))
                .andExpect(jsonPath("$.role").value("BUSINESS"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.accessToken").doesNotExist());

        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).startsWith("$2");
        assertThat(passwordEncoder.matches(PASSWORD, saved.getValue().getPasswordHash())).isTrue();
        assertThat(saved.getValue().getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    void registerWithAdminRoleReturns400AndCreatesNothing() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.com\",\"password\":\"" + PASSWORD + "\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("role"));

        verify(users, never()).saveAndFlush(any(UserAccount.class));
    }

    @Test
    void registerWithUnknownRoleStringReturns400() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@example.com\",\"password\":\"" + PASSWORD + "\",\"role\":\"SUPERUSER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        verify(users, never()).saveAndFlush(any(UserAccount.class));
    }

    @Test
    void registerWithDuplicateEmailReturns409() throws Exception {
        when(users.existsByEmail("taken@example.com")).thenReturn(true);

        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"Taken@Example.com\",\"password\":\"" + PASSWORD + "\",\"role\":\"ENGINEER\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());

        verify(users, never()).saveAndFlush(any(UserAccount.class));
    }

    @Test
    void registerWithInvalidEmailAndShortPasswordReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"short\",\"role\":\"BUSINESS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(containsInAnyOrder("email", "password")));
    }

    @Test
    void loginWithCorrectCredentialsReturnsBearerTokenThatCarriesSubjectAndRole() throws Exception {
        UserAccount account = new UserAccount("biz@example.com", passwordEncoder.encode(PASSWORD),
                UserRole.BUSINESS, UserStatus.ACTIVE, NOW);
        ReflectionTestUtils.setField(account, "id", 42L);
        when(users.findByEmail("biz@example.com")).thenReturn(Optional.of(account));

        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"Biz@Example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(1800))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String token = JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
        Jwt decoded = jwtDecoder.decode(token);
        assertThat(decoded.getSubject()).isEqualTo("42");
        assertThat(decoded.getClaimAsString("role")).isEqualTo("BUSINESS");
    }

    @Test
    void wrongPasswordAndUnknownEmailReturnTheSameGeneric401() throws Exception {
        UserAccount account = new UserAccount("biz@example.com", passwordEncoder.encode(PASSWORD),
                UserRole.BUSINESS, UserStatus.ACTIVE, NOW);
        ReflectionTestUtils.setField(account, "id", 42L);
        when(users.findByEmail("biz@example.com")).thenReturn(Optional.of(account));
        when(users.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        String wrongPassword = loginFailure("biz@example.com", "not-the-password");
        String unknownEmail = loginFailure("nobody@example.com", PASSWORD);

        assertThat(wrongPassword).isEqualTo(unknownEmail);
        assertThat(wrongPassword).contains("\"code\":\"UNAUTHORIZED\"").contains(GENERIC_LOGIN_MESSAGE);
    }

    @Test
    void disabledAccountReturnsTheSameGeneric401EvenWithCorrectPassword() throws Exception {
        UserAccount disabled = new UserAccount("off@example.com", passwordEncoder.encode(PASSWORD),
                UserRole.ENGINEER, UserStatus.DISABLED, NOW);
        ReflectionTestUtils.setField(disabled, "id", 43L);
        when(users.findByEmail("off@example.com")).thenReturn(Optional.of(disabled));

        String disabledBody = loginFailure("off@example.com", PASSWORD);
        String unknownBody = loginFailure("nobody@example.com", PASSWORD);

        assertThat(disabledBody).isEqualTo(unknownBody);
    }

    /** Sends a failed login with a fixed correlation id, so the bodies can be compared exactly. */
    private String loginFailure(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .header(CorrelationIds.HEADER, "corr-login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.correlationId").value("corr-login"))
                .andReturn();
        return result.getResponse().getContentAsString();
    }
}
