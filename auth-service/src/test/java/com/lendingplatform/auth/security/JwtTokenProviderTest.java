package com.lendingplatform.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.lendingplatform.auth.domain.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-key-minimum-256-bits-long-for-hmac-sha";
    private static final long EXPIRATION_MINUTES = 60;

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider(SECRET, EXPIRATION_MINUTES);
    }

    @Test
    void issueToken_returnsParseableTokenWithMatchingClaims() {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();

        String token = jwtTokenProvider.issueToken(userId, Role.CUSTOMER, customerId);

        assertThat(token).isNotBlank();

        Claims claims = parseClaims(token);
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("role", String.class)).isEqualTo(Role.CUSTOMER.name());
        assertThat(claims.get("customerId", String.class)).isEqualTo(customerId.toString());
    }

    @Test
    void issueToken_allowsNullCustomerId() {
        UUID userId = UUID.randomUUID();

        String token = jwtTokenProvider.issueToken(userId, Role.ADMIN, null);

        Claims claims = parseClaims(token);
        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("role", String.class)).isEqualTo(Role.ADMIN.name());
        assertThat(claims.get("customerId")).isNull();
    }

    @Test
    void issueToken_setsExpirationRelativeToConfiguredMinutes() {
        UUID userId = UUID.randomUUID();
        Instant before = Instant.now();

        String token = jwtTokenProvider.issueToken(userId, Role.CUSTOMER, null);

        Claims claims = parseClaims(token);
        Instant issuedAt = claims.getIssuedAt().toInstant();
        Instant expiresAt = claims.getExpiration().toInstant();

        assertThat(issuedAt).isAfterOrEqualTo(before.minusSeconds(5));
        assertThat(Duration.between(issuedAt, expiresAt)).isEqualTo(Duration.ofMinutes(EXPIRATION_MINUTES));
    }

    private Claims parseClaims(String token) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
