package com.lendingplatform.gateway.api;

import java.time.OffsetDateTime;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    /**
     * No method restriction: the CircuitBreaker filter's forward:/fallback preserves the
     * original request's HTTP method (GET, POST, ...), so this must accept all of them.
     */
    @RequestMapping
    public Mono<ResponseEntity<Map<String, Object>>> fallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", OffsetDateTime.now().toString(),
                "status", 503,
                "error", "Service Unavailable",
                "message", "the requested service is temporarily unavailable, please retry shortly")));
    }
}
