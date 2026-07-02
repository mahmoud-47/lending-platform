package com.lendingplatform.notification.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ErrorResponseTest {

    @Test
    void ofBuildsResponseWithCurrentTimestamp() {
        ErrorResponse response = ErrorResponse.of(404, "Not Found", "not found", "/api/v1/x");

        assertThat(response.status()).isEqualTo(404);
        assertThat(response.error()).isEqualTo("Not Found");
        assertThat(response.message()).isEqualTo("not found");
        assertThat(response.path()).isEqualTo("/api/v1/x");
        assertThat(response.timestamp()).isNotNull();
    }
}
