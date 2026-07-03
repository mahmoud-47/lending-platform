package com.lendingplatform.notification.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.notification.exception.ForbiddenException;
import org.junit.jupiter.api.Test;

class RoleGuardTest {

    @Test
    void requireAdmin_allowsAdminRole() {
        assertThatCode(() -> RoleGuard.requireAdmin("ADMIN")).doesNotThrowAnyException();
    }

    @Test
    void requireAdmin_rejectsNonAdminRole() {
        assertThatThrownBy(() -> RoleGuard.requireAdmin("CUSTOMER"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("this operation requires the ADMIN role");
    }

    @Test
    void requireAdmin_rejectsNullRole() {
        assertThatThrownBy(() -> RoleGuard.requireAdmin(null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("this operation requires the ADMIN role");
    }
}
