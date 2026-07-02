package com.lendingplatform.customer.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Makes POST /customers safe to retry: a repeated request carrying the same Idempotency-Key
 * header returns the customer created by the original request instead of creating a duplicate
 * or failing on the email/phone/nationalId uniqueness constraints.
 */
@Entity
@Table(name = "idempotency_keys")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class IdempotencyKey {

    @Id
    @Column(name = "idempotency_key")
    private String key;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public IdempotencyKey(String key, UUID customerId) {
        this.key = key;
        this.customerId = customerId;
        this.createdAt = Instant.now();
    }
}
