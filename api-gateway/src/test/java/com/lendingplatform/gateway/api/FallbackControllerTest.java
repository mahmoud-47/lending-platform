package com.lendingplatform.gateway.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class FallbackControllerTest {

    private final FallbackController controller = new FallbackController();

    @Test
    void fallbackReturnsServiceUnavailableWithExpectedBody() {
        ResponseEntity<Map<String, Object>> response = controller.fallback().block();

        assertThat(response).isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        Map<String, Object> body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.get("status")).isEqualTo(503);
        assertThat(body.get("error")).isEqualTo("Service Unavailable");
        assertThat(body.get("message"))
                .isEqualTo("the requested service is temporarily unavailable, please retry shortly");
        assertThat(body.get("timestamp")).isNotNull();
    }
}
