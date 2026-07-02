package com.lendingplatform.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "repayments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Repayment {

    @Id
    private UUID id;

    @Column(name = "loan_id", nullable = false)
    private UUID loanId;

    @Column(name = "installment_id")
    private UUID installmentId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(nullable = false, unique = true, length = 100)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RepaymentChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RepaymentStatus status;

    @Column(name = "repaid_at", nullable = false)
    private Instant repaidAt;

    private String notes;

    public Repayment(UUID loanId, UUID installmentId, BigDecimal amount, String reference, RepaymentChannel channel) {
        this.id = UUID.randomUUID();
        this.loanId = loanId;
        this.installmentId = installmentId;
        this.amount = amount;
        this.reference = reference;
        this.channel = channel;
        this.status = RepaymentStatus.SUCCESSFUL;
        this.repaidAt = Instant.now();
    }
}
