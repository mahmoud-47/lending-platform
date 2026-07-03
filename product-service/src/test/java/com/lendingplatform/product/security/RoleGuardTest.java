package com.lendingplatform.product.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.product.exception.ForbiddenException;
import org.junit.jupiter.api.Test;

class RoleGuardTest {

    @Test
    void requireAdmin_withAdminRole_doesNotThrow() {
        assertThatCode(() -> RoleGuard.requireAdmin("ADMIN")).doesNotThrowAnyException();
    }

    @Test
    void requireAdmin_withNonAdminRole_throwsForbiddenException() {
        assertThatThrownBy(() -> RoleGuard.requireAdmin("CUSTOMER")).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void requireAdmin_withNullRole_throwsForbiddenException() {
        assertThatThrownBy(() -> RoleGuard.requireAdmin(null)).isInstanceOf(ForbiddenException.class);
    }
}
