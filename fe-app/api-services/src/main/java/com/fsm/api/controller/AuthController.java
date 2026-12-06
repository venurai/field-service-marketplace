package com.fsm.api.controller;

import com.fsm.api.dto.AuthTokenView;
import com.fsm.api.dto.LoginCommand;
import com.fsm.api.dto.LoginRequest;
import com.fsm.api.dto.RegisterCommand;
import com.fsm.api.dto.RegisterRequest;
import com.fsm.api.dto.UserView;
import com.fsm.api.service.AuthService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

/** Public endpoints for registration and login. Thin: maps HTTP to commands and back. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService");
    }

    @PostMapping("/register")
    public ResponseEntity<UserView> register(@RequestBody RegisterRequest request) {
        UserView user = authService.register(
                new RegisterCommand(request.email(), request.password(), request.role()));
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/login")
    public AuthTokenView login(@RequestBody LoginRequest request) {
        return authService.login(new LoginCommand(request.email(), request.password()));
    }
}
