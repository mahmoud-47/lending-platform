package com.lendingplatform.loan.domain;

import com.lendingplatform.loan.common.Auditable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "loans")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Loan extends Auditable {

    @Id
    private UUID id;

    @Column(name = "loan_ref", nullable = false, unique = true, length = 20)
    private String loanRef;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(name = "principal_amount", nullable = false)
    private BigDecimal principalAmount;

    @Column(name = "outstanding_balance", nullable = false)
    private BigDecimal outstandingBalance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "repayment_structure", nullable = false)
    private RepaymentStructure repaymentStructure;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle_type", nullable = false)
    private BillingCycleType billingCycleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "tenure_type", nullable = false)
    private TenureType tenureType;

    @Column(name = "tenure_value", nullable = false)
    private Integer tenureValue;

    @Column(name = "disbursed_at")
    private Instant disbursedAt;

    @Column(name = "maturity_date")
    private LocalDate maturityDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "overdue_at")
    private Instant overdueAt;

    @Column(name = "written_off_at")
    private Instant writtenOffAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    private String notes;

    @OneToMany(mappedBy = "loan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("installmentNumber ASC")
    private List<Installment> installments = new ArrayList<>();

    @Version
    @Column(name = "version")
    private Long version;

    public Loan(
            String loanRef,
            UUID customerId,
            UUID productId,
            BigDecimal principalAmount,
            RepaymentStructure repaymentStructure,
            BillingCycleType billingCycleType,
            TenureType tenureType,
            Integer tenureValue,
            Instant disbursedAt,
            LocalDate maturityDate) {
        this.id = UUID.randomUUID();
        this.loanRef = loanRef;
        this.customerId = customerId;
        this.productId = productId;
        this.principalAmount = principalAmount;
        this.outstandingBalance = principalAmount;
        this.status = LoanStatus.OPEN;
        this.repaymentStructure = repaymentStructure;
        this.billingCycleType = billingCycleType;
        this.tenureType = tenureType;
        this.tenureValue = tenureValue;
        this.disbursedAt = disbursedAt;
        this.maturityDate = maturityDate;
        this.dueDate = maturityDate;
    }

    public void addInstallment(Installment installment) {
        installments.add(installment);
        installment.setLoan(this);
    }

    public void chargeFee(BigDecimal amount) {
        this.outstandingBalance = this.outstandingBalance.add(amount);
    }

    public void applyRepayment(BigDecimal amount) {
        this.outstandingBalance = this.outstandingBalance.subtract(amount);
        if (this.outstandingBalance.compareTo(BigDecimal.ZERO) < 0) {
            this.outstandingBalance = BigDecimal.ZERO;
        }
    }

    public boolean isFullyRepaid() {
        return outstandingBalance.compareTo(BigDecimal.ZERO) <= 0;
    }

    public boolean isInstallmentBased() {
        return repaymentStructure == RepaymentStructure.INSTALLMENT;
    }
}
