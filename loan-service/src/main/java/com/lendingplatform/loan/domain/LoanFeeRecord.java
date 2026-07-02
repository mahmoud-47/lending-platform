package com.lendingplatform.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One row per fee actually charged. The (loan_id, fee_type, charged_for) uniqueness constraint
 * is what makes sweep-job fee application idempotent: a retried run re-evaluates every loan but
 * skips any combination that already has a record here.
 */
@Entity
@Table(name = "loan_fee_records")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoanFeeRecord {

    @Id
    private UUID id;

    @Column(name = "loan_id", nullable = false)
    private UUID loanId;

    @Column(name = "installment_id")
    private UUID installmentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false)
    private FeeType feeType;

    private String description;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "charged_for", nullable = false)
    private LocalDate chargedFor;

    @Column(name = "charged_at", nullable = false)
    private Instant chargedAt;

    @Column(nullable = false)
    private boolean waived = false;

    public LoanFeeRecord(UUID loanId, UUID installmentId, FeeType feeType, String description, BigDecimal amount, LocalDate chargedFor) {
        this.id = UUID.randomUUID();
        this.loanId = loanId;
        this.installmentId = installmentId;
        this.feeType = feeType;
        this.description = description;
        this.amount = amount;
        this.chargedFor = chargedFor;
        this.chargedAt = Instant.now();
    }
}
