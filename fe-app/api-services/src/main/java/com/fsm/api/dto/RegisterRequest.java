package com.fsm.api.dto;

import com.fsm.api.entity.UserRole;

/**
 * HTTP body for POST /api/v1/auth/register. Role is parsed by Jackson; ADMIN parses and is then
 * rejected by the service. Unknown role strings fail to parse and return 400.
 */
public record RegisterRequest(String email, String password, UserRole role) {
}
