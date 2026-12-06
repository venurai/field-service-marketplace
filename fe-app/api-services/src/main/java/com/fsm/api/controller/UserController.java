package com.fsm.api.controller;

import com.fsm.api.dto.UserView;
import com.fsm.api.service.AuthService;
import com.fsm.api.service.JwtService;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

/** Endpoints for the signed-in caller. Identity and role come from the validated token, never from request data. */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal Jwt jwt) {
        return authService.currentUser(jwt.getSubject(), jwt.getClaimAsString(JwtService.ROLE_CLAIM));
    }
}
