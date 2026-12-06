package com.fsm.api.dto;

/** HTTP body for POST /api/v1/auth/login. */
public record LoginRequest(String email, String password) {
}
