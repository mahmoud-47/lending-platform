package com.lendingplatform.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.gateway.security.JwtTokenValidator;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationGlobalFilterTest {

    private static final String SECRET = "unit-test-secret-key-at-least-32-bytes-long";

    @Mock
    private GatewayFilterChain chain;

    private JwtTokenValidator jwtTokenValidator;
    private JwtAuthenticationGlobalFilter filter;

    @BeforeEach
    void setUp() {
        jwtTokenValidator = new JwtTokenValidator(SECRET);
        filter = new JwtAuthenticationGlobalFilter(jwtTokenValidator);
    }

    private String validToken(String subject, String role, String customerId) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        var builder = Jwts.builder()
                .subject(subject)
                .claim("role", role)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)));
        if (customerId != null) {
            builder.claim("customerId", customerId);
        }
        return builder.signWith(key).compact();
    }

    @Test
    void publicExactPathBypassesAuth() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        MockServerHttpRequest request = MockServerHttpRequest.post("/auth/login").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain).filter(exchange);
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    void publicPrefixPathBypassesAuth() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        MockServerHttpRequest request = MockServerHttpRequest.get("/swagger-ui/index.html").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain).filter(exchange);
    }

    @Test
    void pathContainingApiDocsBypassesAuthEvenWithoutMatchingPrefix() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        MockServerHttpRequest request = MockServerHttpRequest.get("/loan-service/v3/api-docs").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain).filter(exchange);
    }

    @Test
    void optionsRequestBypassesAuthRegardlessOfPath() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        MockServerHttpRequest request = MockServerHttpRequest.options("/loans/123").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        verify(chain).filter(exchange);
    }

    @Test
    void missingAuthorizationHeaderRejectsWithUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/loans/123").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Auth-Error")).isEqualTo("missing bearer token");
    }

    @Test
    void nonBearerAuthorizationHeaderRejectsWithUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/loans/123")
                .header(HttpHeaders.AUTHORIZATION, "Basic abc123")
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Auth-Error")).isEqualTo("missing bearer token");
    }

    @Test
    void malformedTokenRejectsWithUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/loans/123")
                .header(HttpHeaders.AUTHORIZATION, "Bearer not-a-real-jwt")
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getHeaders().getFirst("X-Auth-Error")).isEqualTo("invalid or expired token");
    }

    @Test
    void validTokenMutatesRequestWithUserHeadersAndStripsAuthorization() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        String token = validToken("user-42", "CUSTOMER", null);
        MockServerHttpRequest request = MockServerHttpRequest.get("/loans/123")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(chain).filter(captor.capture());
        ServerWebExchange mutatedExchange = captor.getValue();
        HttpHeaders headers = mutatedExchange.getRequest().getHeaders();

        assertThat(headers.getFirst("X-User-Id")).isEqualTo("user-42");
        assertThat(headers.getFirst("X-User-Role")).isEqualTo("CUSTOMER");
        assertThat(headers.getFirst("X-Customer-Id")).isNull();
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isNull();
    }

    @Test
    void validTokenWithCustomerIdClaimAddsCustomerIdHeader() {
        when(chain.filter(any())).thenReturn(Mono.empty());
        String token = validToken("user-42", "CUSTOMER", "cust-999");
        MockServerHttpRequest request = MockServerHttpRequest.get("/loans/123")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        filter.filter(exchange, chain).block();

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(chain).filter(captor.capture());
        HttpHeaders headers = captor.getValue().getRequest().getHeaders();

        assertThat(headers.getFirst("X-Customer-Id")).isEqualTo("cust-999");
    }

    @Test
    void filterHasNegativeOrderSoItRunsBeforeRouting() {
        assertThat(filter.getOrder()).isEqualTo(-1);
    }
}
