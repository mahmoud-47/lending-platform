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

    public ProductFee(FeeType feeType, ChargeMode chargeMode, BigDecimal amount, BigDecimal rate, Integer daysAfterDue) {
        this.id = UUID.randomUUID();
        this.feeType = feeType;
        this.chargeMode = chargeMode;
        this.amount = amount;
        this.rate = rate;
        this.daysAfterDue = daysAfterDue;
    }
}
