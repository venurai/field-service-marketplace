package com.fsm.api.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import javax.crypto.SecretKey;

import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityConfigTest {

    @Test
    void rejectsMissingSecret() {
        assertThatThrownBy(() -> SecurityConfig.signingKey(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FSM_JWT_SECRET");
    }

    @Test
    void rejectsSecretShorterThanThirtyTwoBytesWithoutEchoingIt() {
        String tooShort = "x".repeat(31);

        assertThatThrownBy(() -> SecurityConfig.signingKey(tooShort))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes")
                .hasMessageNotContaining(tooShort);
    }

    @Test
    void acceptsSecretOfThirtyTwoBytes() {
        SecretKey key = SecurityConfig.signingKey("a".repeat(32));

        assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
        assertThat(key.getEncoded()).hasSize(32);
    }

    @Test
    void decoderAcceptsTokenSignedWithSameKey() throws Exception {
        SecretKey key = SecurityConfig.signingKey(TestJwtSecret.value());
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("42")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .claim("role", "BUSINESS")
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        Jwt decoded = new SecurityConfig().jwtDecoder(key).decode(token);

        assertThat(decoded.getSubject()).isEqualTo("42");
        assertThat(decoded.getClaimAsString("role")).isEqualTo("BUSINESS");
    }

    @Test
    void decoderRejectsTokenSignedWithAnotherSecret() {
        SecretKey signing = SecurityConfig.signingKey("a".repeat(32));
        SecretKey verifying = SecurityConfig.signingKey("b".repeat(32));
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(signing));
        Instant now = Instant.now();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(),
                JwtClaimsSet.builder().subject("42").issuedAt(now).expiresAt(now.plusSeconds(600)).build()))
                .getTokenValue();
        JwtDecoder decoder = new SecurityConfig().jwtDecoder(verifying);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void roleClaimBecomesRoleAuthority() {
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "HS256")
                .subject("42")
                .claim("role", "ENGINEER")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .build();
        JwtAuthenticationConverter converter = SecurityConfig.jwtAuthenticationConverter();

        AbstractAuthenticationToken authentication = converter.convert(jwt);

        Set<String> authorities = authentication.getAuthorities().stream()
                .map(Object::toString)
                .collect(Collectors.toSet());
        assertThat(authorities).containsExactly("ROLE_ENGINEER");
        assertThat(authentication.getName()).isEqualTo("42");
    }
}
