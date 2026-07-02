package com.lendingplatform.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "installments")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Installment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loan_id", nullable = false)
    private Loan loan;

    @Column(name = "installment_number", nullable = false)
    private int installmentNumber;

    @Column(name = "principal_amount", nullable = false)
    private BigDecimal principalAmount;

    @Column(name = "fee_amount", nullable = false)
    private BigDecimal feeAmount;

    @Column(name = "total_due", nullable = false)
    private BigDecimal totalDue;

    @Column(name = "amount_paid", nullable = false)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InstallmentStatus status = InstallmentStatus.PENDING;

    public Installment(int installmentNumber, BigDecimal principalAmount, BigDecimal feeAmount, LocalDate dueDate) {
        this.id = UUID.randomUUID();
        this.installmentNumber = installmentNumber;
        this.principalAmount = principalAmount;
        this.feeAmount = feeAmount;
        this.totalDue = principalAmount.add(feeAmount);
        this.dueDate = dueDate;
    }

    public BigDecimal remainingDue() {
        return totalDue.subtract(amountPaid);
    }

    public boolean isSettled() {
        return status == InstallmentStatus.PAID || status == InstallmentStatus.WAIVED;
    }

    /**
     * Applies up to {@code available} towards this installment and returns however much of it
     * was actually used, so the caller (the repayment waterfall) knows how much is left to
     * spill into the next installment.
     */
    public BigDecimal applyPayment(BigDecimal available) {
        BigDecimal remaining = remainingDue();
        BigDecimal applied = available.min(remaining);
        this.amountPaid = this.amountPaid.add(applied);
        if (remainingDue().compareTo(BigDecimal.ZERO) <= 0) {
            this.status = InstallmentStatus.PAID;
            this.paidAt = Instant.now();
        }
        return applied;
    }

    public void markOverdue() {
        if (status == InstallmentStatus.PENDING) {
            this.status = InstallmentStatus.OVERDUE;
        }
    }
}
