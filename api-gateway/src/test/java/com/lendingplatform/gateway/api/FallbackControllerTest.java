package com.lendingplatform.gateway.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

@WebFluxTest(FallbackController.class)
class FallbackControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void fallbackGetReturnsServiceUnavailableWithExpectedBody() {
        webTestClient
                .get()
                .uri("/fallback")
                .exchange()
                .expectStatus()
                .isEqualTo(503)
                .expectHeader()
                .contentType(MediaType.APPLICATION_JSON)
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo(503)
                .jsonPath("$.error")
                .isEqualTo("Service Unavailable")
                .jsonPath("$.message")
                .isEqualTo("the requested service is temporarily unavailable, please retry shortly")
                .jsonPath("$.timestamp")
                .value(timestamp -> assertThat(OffsetDateTime.parse((String) timestamp)).isNotNull());
    }

    @Test
    void fallbackPostReturnsServiceUnavailableRegardlessOfMethod() {
        webTestClient
                .post()
                .uri("/fallback")
                .exchange()
                .expectStatus()
                .isEqualTo(503)
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo(503)
                .jsonPath("$.error")
                .isEqualTo("Service Unavailable")
                .jsonPath("$.message")
                .isEqualTo("the requested service is temporarily unavailable, please retry shortly");
    }

    @Test
    void fallbackPutReturnsServiceUnavailableRegardlessOfMethod() {
        webTestClient
                .put()
                .uri("/fallback")
                .exchange()
                .expectStatus()
                .isEqualTo(503)
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo(503)
                .jsonPath("$.error")
                .isEqualTo("Service Unavailable")
                .jsonPath("$.message")
                .isEqualTo("the requested service is temporarily unavailable, please retry shortly");
    }

    @Test
    void fallbackDeleteReturnsServiceUnavailableRegardlessOfMethod() {
        webTestClient
                .delete()
                .uri("/fallback")
                .exchange()
                .expectStatus()
                .isEqualTo(503)
                .expectBody()
                .jsonPath("$.status")
                .isEqualTo(503)
                .jsonPath("$.error")
                .isEqualTo("Service Unavailable")
                .jsonPath("$.message")
                .isEqualTo("the requested service is temporarily unavailable, please retry shortly");
    }
}
