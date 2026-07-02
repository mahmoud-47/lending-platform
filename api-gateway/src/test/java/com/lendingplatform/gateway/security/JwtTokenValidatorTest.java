package com.lendingplatform.gateway.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtTokenValidatorTest {

    private static final String SECRET = "unit-test-secret-key-at-least-32-bytes-long";

    private final JwtTokenValidator validator = new JwtTokenValidator(SECRET);

    @Test
    void validateParsesClaimsFromWellSignedToken() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("user-123")
                .claim("role", "ADMIN")
                .claim("customerId", "cust-456")
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(key)
                .compact();

        Claims claims = validator.validate(token);

        assertThat(claims.getSubject()).isEqualTo("user-123");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(claims.get("customerId", String.class)).isEqualTo("cust-456");
    }

    @Test
    void validateThrowsOnGarbageToken() {
        assertThatThrownBy(() -> validator.validate("this.is.not-a-jwt"))
                .isInstanceOfAny(JwtException.class, IllegalArgumentException.class);
    }

    @Test
    void validateThrowsWhenSignedWithDifferentKey() {
        SecretKey otherKey = Keys.hmacShaKeyFor(
                "a-completely-different-secret-key-that-is-long".getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("user-123")
                .signWith(otherKey)
                .compact();

        assertThatThrownBy(() -> validator.validate(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void validateThrowsOnExpiredToken() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder()
                .subject("user-123")
                .issuedAt(Date.from(Instant.now().minusSeconds(7200)))
                .expiration(Date.from(Instant.now().minusSeconds(3600)))
                .signWith(key)
                .compact();

        assertThatThrownBy(() -> validator.validate(token)).isInstanceOf(JwtException.class);
    }
}
