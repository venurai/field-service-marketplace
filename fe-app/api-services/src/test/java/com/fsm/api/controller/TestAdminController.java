package com.fsm.api.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only endpoint that requires ADMIN. It exists so the 403 path can be tested without a
 * production endpoint. It must never be copied into src/main.
 */
@RestController
public class TestAdminController {

    @GetMapping("/api/v1/test-only/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public String admin() {
        return "ok";
    }
}
