package com.lendingplatform.customer.domain;

import com.lendingplatform.customer.messaging.LoanEventType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Records that a given loan event was already applied to a credit profile, so a redelivered
 * RabbitMQ message is a no-op instead of double-counting a loan or repayment.
 */
@Entity
@Table(name = "processed_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProcessedEvent {

    @Id
    private UUID id;

    @Column(name = "loan_id", nullable = false)
    private UUID loanId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private LoanEventType eventType;

    @Column(name = "event_timestamp", nullable = false)
    private Instant eventTimestamp;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    public ProcessedEvent(UUID loanId, LoanEventType eventType, Instant eventTimestamp) {
        this.id = UUID.randomUUID();
        this.loanId = loanId;
        this.eventType = eventType;
        this.eventTimestamp = eventTimestamp;
        this.processedAt = Instant.now();
    }
}
