package com.lendingplatform.product.domain;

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
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "product_fees")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductFee {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private LoanProduct product;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false)
    private FeeType feeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "charge_mode", nullable = false)
    private ChargeMode chargeMode;

    private BigDecimal amount;

    private BigDecimal rate;

    @Column(name = "days_after_due")
    private Integer daysAfterDue;

    /** Only meaningful when {@code feeType == SERVICE_FEE}; null means AT_DISBURSEMENT. */
    @Enumerated(EnumType.STRING)
    @Column(name = "service_fee_timing")
    private ServiceFeeTiming serviceFeeTiming;

    /** Only meaningful when {@code serviceFeeTiming == POST_DISBURSEMENT}. */
    @Column(name = "days_after_disbursement")
    private Integer daysAfterDisbursement;

    /** Only meaningful when {@code feeType == DAILY_FEE}; null/0 means accrual starts immediately. */
    @Column(name = "accrual_grace_period_days")
    private Integer accrualGracePeriodDays;

    /** Only meaningful when {@code feeType == DAILY_FEE}; null means no cap. */
    @Column(name = "max_accrual_amount")
    private BigDecimal maxAccrualAmount;

    public ProductFee(FeeType feeType, ChargeMode chargeMode, BigDecimal amount, BigDecimal rate, Integer daysAfterDue) {
        this(feeType, chargeMode, amount, rate, daysAfterDue, null, null, null, null);
    }

    public ProductFee(
            FeeType feeType,
            ChargeMode chargeMode,
            BigDecimal amount,
            BigDecimal rate,
            Integer daysAfterDue,
            ServiceFeeTiming serviceFeeTiming,
            Integer daysAfterDisbursement,
            Integer accrualGracePeriodDays,
            BigDecimal maxAccrualAmount) {
        this.id = UUID.randomUUID();
        this.feeType = feeType;
        this.chargeMode = chargeMode;
        this.amount = amount;
        this.rate = rate;
        this.daysAfterDue = daysAfterDue;
        this.serviceFeeTiming = serviceFeeTiming;
        this.daysAfterDisbursement = daysAfterDisbursement;
        this.accrualGracePeriodDays = accrualGracePeriodDays;
        this.maxAccrualAmount = maxAccrualAmount;
    }
}
