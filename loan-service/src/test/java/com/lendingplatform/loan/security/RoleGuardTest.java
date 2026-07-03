package com.lendingplatform.loan.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.loan.exception.ForbiddenException;
import org.junit.jupiter.api.Test;

class RoleGuardTest {

    @Test
    void requireAdmin_adminRole_doesNotThrow() {
        assertThatCode(() -> RoleGuard.requireAdmin("ADMIN")).doesNotThrowAnyException();
    }

    @Test
    void requireAdmin_nonAdminRole_throwsForbidden() {
        assertThatThrownBy(() -> RoleGuard.requireAdmin("CUSTOMER"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ADMIN");
    }

    @Test
    void requireAdmin_nullRole_throwsForbidden() {
        assertThatThrownBy(() -> RoleGuard.requireAdmin(null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ADMIN");
    }
}
