package com.fsm.api.service;

import com.fsm.api.entity.UserRole;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-06T10:15:30Z");

    @Mock
    private JwtEncoder encoder;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void issuesHs256TokenWithSubjectRoleAndThirtyMinuteLifetime() {
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(jwt("token-value"));
        JwtService service = new JwtService(encoder, clock);

        String token = service.issueAccessToken(42L, UserRole.ENGINEER);

        assertThat(token).isEqualTo("token-value");
        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(encoder).encode(captor.capture());
        JwtEncoderParameters parameters = captor.getValue();
        assertThat(parameters.getJwsHeader().getAlgorithm()).isEqualTo(MacAlgorithm.HS256);
        JwtClaimsSet claims = parameters.getClaims();
        assertThat(claims.getSubject()).isEqualTo("42");
        String role = claims.getClaim(JwtService.ROLE_CLAIM);
        assertThat(role).isEqualTo("ENGINEER");
        assertThat(claims.getIssuedAt()).isEqualTo(NOW);
        assertThat(claims.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(30)));
    }

    @Test
    void accessTokenLifetimeIsThirtyMinutes() {
        assertThat(JwtService.ACCESS_TOKEN_LIFETIME).isEqualTo(Duration.ofMinutes(30));
    }

    @Test
    void rejectsNullRoleWithoutCallingEncoder() {
        JwtService service = new JwtService(encoder, clock);

        assertThatThrownBy(() -> service.issueAccessToken(1L, null))
                .isInstanceOf(NullPointerException.class);
        verifyNoInteractions(encoder);
    }

    private static Jwt jwt(String value) {
        return Jwt.withTokenValue(value)
                .header("alg", "HS256")
                .claim("sub", "42")
                .build();
    }
}
