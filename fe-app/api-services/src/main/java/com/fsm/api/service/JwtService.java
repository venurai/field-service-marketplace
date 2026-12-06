package com.fsm.api.service;

import com.fsm.api.entity.UserRole;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Issues HS256 access tokens. Validation happens in the resource server (SecurityConfig).
 * Claims: sub = user id, role = role name, iat and exp from the Clock bean.
 */
@Service
public class JwtService {

    /** Name of the claim that carries the single role of the user. */
    public static final String ROLE_CLAIM = "role";

    /** Lifetime of an access token. There are no refresh tokens yet (ADR 0001). */
    public static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofMinutes(30);

    private final JwtEncoder encoder;
    private final Clock clock;

    JwtService(JwtEncoder encoder, Clock clock) {
        this.encoder = Objects.requireNonNull(encoder, "encoder");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public String issueAccessToken(long userId, UserRole role) {
        Objects.requireNonNull(role, "role");
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(Long.toString(userId))
                .issuedAt(now)
                .expiresAt(now.plus(ACCESS_TOKEN_LIFETIME))
                .claim(ROLE_CLAIM, role.name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
