package com.lendingplatform.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import com.lendingplatform.gateway.security.JwtTokenValidator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import reactor.core.publisher.Mono;

/**
 * Validates every request's JWT locally (no call to auth-service - see ARCHITECTURE.md "JWT
 * and the Gateway") and forwards the caller's identity as X-User-Id/X-User-Role/X-Customer-Id
 * headers, stripping the original Authorization header. Downstream services trust these
 * headers because nothing except this gateway can reach them.
 */
@Component
public class JwtAuthenticationGlobalFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationGlobalFilter.class);

    private static final List<String> PUBLIC_EXACT_PATHS = List.of("/auth/register", "/auth/login", "/fallback");
    private static final List<String> PUBLIC_PATH_PREFIXES =
            List.of("/swagger-ui", "/v3/api-docs", "/webjars", "/actuator");

    private final JwtTokenValidator jwtTokenValidator;

    public JwtAuthenticationGlobalFilter(JwtTokenValidator jwtTokenValidator) {
        this.jwtTokenValidator = jwtTokenValidator;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (exchange.getRequest().getMethod() == HttpMethod.OPTIONS) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getURI().getPath();
        if (isPublic(path)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, "missing bearer token");
        }

        try {
            Claims claims = jwtTokenValidator.validate(authHeader.substring(7));
            ServerHttpRequest.Builder mutatedRequest = exchange.getRequest().mutate()
                    .header("X-User-Id", claims.getSubject())
                    .header("X-User-Role", claims.get("role", String.class));

            String customerId = claims.get("customerId", String.class);
            if (customerId != null) {
                mutatedRequest.header("X-Customer-Id", customerId);
            }
            mutatedRequest.headers(headers -> headers.remove(HttpHeaders.AUTHORIZATION));

            return chain.filter(exchange.mutate().request(mutatedRequest.build()).build());
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Rejecting request to {}: {}", path, ex.getMessage());
            return reject(exchange, "invalid or expired token");
        }
    }

    private boolean isPublic(String path) {
        return PUBLIC_EXACT_PATHS.stream().anyMatch(path::equals)
                || PUBLIC_PATH_PREFIXES.stream().anyMatch(path::startsWith)
                || path.contains("/v3/api-docs");
    }

    private Mono<Void> reject(ServerWebExchange exchange, String reason) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("X-Auth-Error", reason);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
