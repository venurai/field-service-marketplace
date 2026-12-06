package com.fsm.api.dto;

import com.fsm.api.entity.UserRole;

/** Input for AuthService.register. The password is raw here and is hashed by the service. Never log it. */
public record RegisterCommand(String email, String password, UserRole role) {
}
