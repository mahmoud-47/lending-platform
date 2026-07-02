package com.lendingplatform.product.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorResponseTest {

    @Test
    void of_buildsErrorResponseWithCurrentTimestamp() {
        ErrorResponse response = ErrorResponse.of(404, "Not Found", "product not found", "/api/v1/products/1");

        assertThat(response.status()).isEqualTo(404);
        assertThat(response.error()).isEqualTo("Not Found");
        assertThat(response.message()).isEqualTo("product not found");
        assertThat(response.path()).isEqualTo("/api/v1/products/1");
        assertThat(response.timestamp()).isNotNull();
    }
}
