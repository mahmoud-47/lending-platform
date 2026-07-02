package com.lendingplatform.customer.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorResponseTest {

    @Test
    void of_createsErrorResponseWithCurrentTimestamp() {
        ErrorResponse errorResponse = ErrorResponse.of(404, "Not Found", "Customer not found", "/api/v1/customers/123");

        assertThat(errorResponse.status()).isEqualTo(404);
        assertThat(errorResponse.error()).isEqualTo("Not Found");
        assertThat(errorResponse.message()).isEqualTo("Customer not found");
        assertThat(errorResponse.path()).isEqualTo("/api/v1/customers/123");
        assertThat(errorResponse.timestamp()).isNotNull();
    }
}
