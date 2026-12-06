package com.fsm.api.dto;

/** Input for AuthService.login. The password is raw here. Never log it. */
public record LoginCommand(String email, String password) {
}
