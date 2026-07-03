package com.lendingplatform.notification.security;

import com.lendingplatform.notification.exception.ForbiddenException;

/**
 * Downstream services trust the X-User-Role header the gateway forwards after validating the
 * caller's JWT (the gateway is the only way to reach this service). This is the one place each
 * admin-only endpoint checks it, rather than repeating the comparison inline everywhere.
 */
public final class RoleGuard {

    private static final String ADMIN_ROLE = "ADMIN";

    private RoleGuard() {
    }

    public static void requireAdmin(String role) {
        if (!ADMIN_ROLE.equals(role)) {
            throw new ForbiddenException("this operation requires the ADMIN role");
        }
    }
}
