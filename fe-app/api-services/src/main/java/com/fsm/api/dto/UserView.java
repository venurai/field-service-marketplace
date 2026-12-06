package com.fsm.api.dto;

import com.fsm.api.entity.UserRole;

import java.time.Instant;

/** Read model for a user account. Never contains the password hash. */
public record UserView(
        Long id,
        String email,
        UserRole role,
        Instant createdAt) {
}
