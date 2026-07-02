package com.lendingplatform.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Self-registration always creates a CUSTOMER account - there is deliberately no role field
 * here, so a caller cannot request ADMIN. ADMIN accounts are seed-data-only (see V2__seed_demo_users.sql).
 */
public record RegisterRequest(
        @NotBlank String username,
        @NotBlank @Size(min = 8, message = "must be at least 8 characters") String password) {
}
