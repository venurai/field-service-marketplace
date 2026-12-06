package com.fsm.api.controller;

import com.fsm.api.common.CorrelationIds;
import com.fsm.api.config.ClockConfig;
import com.fsm.api.config.SecurityConfig;
import com.fsm.api.config.TestJwtSecret;
import com.fsm.api.dto.UserView;
import com.fsm.api.entity.UserRole;
import com.fsm.api.service.AuthService;
import com.fsm.api.service.JwtService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Bearer token handling, 401/403 bodies and role mapping, through the real security filter chain. */
@WebMvcTest(controllers = {AuthController.class, UserController.class, TestAdminController.class})
@Import({SecurityConfig.class, ClockConfig.class, JwtService.class})
class AuthSecurityTest {

    private static final String CORRELATION_ID = "corr-security-1";

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("fsm.jwt.secret", TestJwtSecret::value);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @Test
    void meWithoutTokenReturns401WithBearerChallengeAndProblemBody() throws Exception {
        mvc.perform(get("/api/v1/users/me").header(CorrelationIds.HEADER, CORRELATION_ID))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").value("Authentication is required."))
                .andExpect(jsonPath("$.correlationId").value(CORRELATION_ID))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void meWithValidTokenReturns200WithCallersAccount() throws Exception {
        String token = jwtService.issueAccessToken(42L, UserRole.BUSINESS);
        when(authService.currentUser(anyString(), anyString())).thenReturn(
                new UserView(42L, "biz@example.com", UserRole.BUSINESS, Instant.parse("2026-12-06T10:15:30Z")));

        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.email").value("biz@example.com"))
                .andExpect(jsonPath("$.role").value("BUSINESS"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void meReceivesSubjectAndRoleFromTokenNotFromRequestData() throws Exception {
        String token = jwtService.issueAccessToken(42L, UserRole.ENGINEER);
        when(authService.currentUser("42", "ENGINEER")).thenReturn(
                new UserView(42L, "eng@example.com", UserRole.ENGINEER, Instant.parse("2026-12-06T10:15:30Z")));

        mvc.perform(get("/api/v1/users/me?role=ADMIN&id=1")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ENGINEER"));
    }

    @Test
    void roleRestrictedEndpointReturns403ForNonAdminToken() throws Exception {
        String token = jwtService.issueAccessToken(7L, UserRole.ENGINEER);

        mvc.perform(get("/api/v1/test-only/admin")
                        .header("Authorization", "Bearer " + token)
                        .header(CorrelationIds.HEADER, CORRELATION_ID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.correlationId").value(CORRELATION_ID))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void roleRestrictedEndpointAllowsAdminToken() throws Exception {
        String token = jwtService.issueAccessToken(1L, UserRole.ADMIN);

        mvc.perform(get("/api/v1/test-only/admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        Instant twoHoursAgo = Instant.now().minusSeconds(7200);
        String token = encoderWith(TestJwtSecret.value()).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .subject("42")
                        .issuedAt(twoHoursAgo)
                        .expiresAt(twoHoursAgo.plusSeconds(1800))
                        .claim("role", "BUSINESS")
                        .build()))
                .getTokenValue();

        mvc.perform(get("/api/v1/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void tokenSignedWithAnotherSecretReturns401() throws Exception {
        String token = jwtService.issueAccessToken(42L, UserRole.BUSINESS);
        String forged = encoderWith("another-" + TestJwtSecret.value()).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder()
                        .subject("42")
                        .issuedAt(Instant.now())
                        .expiresAt(Instant.now().plusSeconds(600))
                        .claim("role", "ADMIN")
                        .build()))
                .getTokenValue();

        mvc.perform(get("/api/v1/test-only/admin").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        // The genuine token is still accepted by the same chain (sanity check that the rejection is about the signature).
        mvc.perform(get("/api/v1/test-only/admin").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownPathWithoutTokenIsDeniedByDefault() throws Exception {
        mvc.perform(get("/api/v1/jobs"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    private static JwtEncoder encoderWith(String secret) {
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }
}
