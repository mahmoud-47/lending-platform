package com.lendingplatform.customer.domain;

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
import lombok.Setter;

@Entity
@Table(name = "credit_profiles")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CreditProfile {

    private static final int STARTING_SCORE = 850;
    private static final int MIN_SCORE = 300;
    private static final int MAX_SCORE = 850;
    private static final int POINTS_PER_DEFAULT = 100;
    private static final int PENALTY_FOR_MANY_ACTIVE_LOANS = 50;
    private static final int ACTIVE_LOANS_THRESHOLD = 3;

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false, unique = true)
    private UUID customerId;

    @Column(name = "total_loans_count", nullable = false)
    private int totalLoansCount = 0;

    @Column(name = "active_loans_count", nullable = false)
    private int activeLoansCount = 0;

    @Column(name = "default_count", nullable = false)
    private int defaultCount = 0;

    @Column(name = "total_repaid_amount", nullable = false)
    private BigDecimal totalRepaidAmount = BigDecimal.ZERO;

    @Column(name = "credit_score", nullable = false)
    private int creditScore = STARTING_SCORE;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_band", nullable = false)
    private RiskBand riskBand = RiskBand.LOW;

    @Column(name = "last_evaluated_at")
    private Instant lastEvaluatedAt;

    public CreditProfile(UUID customerId) {
        this.id = UUID.randomUUID();
        this.customerId = customerId;
    }

    public void registerNewLoan() {
        totalLoansCount++;
        activeLoansCount++;
        recalculate();
    }

    public void registerRepayment(BigDecimal amount, boolean loanNowClosed) {
        totalRepaidAmount = totalRepaidAmount.add(amount);
        if (loanNowClosed) {
            activeLoansCount = Math.max(0, activeLoansCount - 1);
        }
        recalculate();
    }

    public void registerWriteOff() {
        defaultCount++;
        activeLoansCount = Math.max(0, activeLoansCount - 1);
        recalculate();
    }

    private void recalculate() {
        int score = STARTING_SCORE
                - (defaultCount * POINTS_PER_DEFAULT)
                - (activeLoansCount > ACTIVE_LOANS_THRESHOLD ? PENALTY_FOR_MANY_ACTIVE_LOANS : 0);
        this.creditScore = Math.min(MAX_SCORE, Math.max(MIN_SCORE, score));
        this.riskBand = bandFor(this.creditScore);
        this.lastEvaluatedAt = Instant.now();
    }

    private RiskBand bandFor(int score) {
        if (score < 500) {
            return RiskBand.HIGH;
        }
        if (score < 700) {
            return RiskBand.MEDIUM;
        }
        return RiskBand.LOW;
    }
}
