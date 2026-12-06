package com.fsm.api.dto;

/** Response body for a successful login. expiresIn is in seconds. */
public record AuthTokenView(String accessToken, String tokenType, long expiresIn) {
}
