package com.lendingplatform.product.domain;

import com.lendingplatform.product.common.Auditable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "loan_products")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LoanProduct extends Auditable {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    @Column(name = "min_amount", nullable = false)
    private BigDecimal minAmount;

    @Column(name = "max_amount", nullable = false)
    private BigDecimal maxAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "tenure_type", nullable = false)
    private TenureType tenureType;

    @Enumerated(EnumType.STRING)
    @Column(name = "tenure_structure", nullable = false)
    private TenureStructure tenureStructure;

    @Column(name = "tenure_value")
    private Integer tenureValue;

    @Column(name = "min_tenure")
    private Integer minTenure;

    @Column(name = "max_tenure")
    private Integer maxTenure;

    @Enumerated(EnumType.STRING)
    @Column(name = "repayment_structure", nullable = false)
    private RepaymentStructure repaymentStructure;

    @Column(name = "installment_count")
    private Integer installmentCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_cycle_type", nullable = false)
    private BillingCycleType billingCycleType;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductFee> fees = new ArrayList<>();

    public LoanProduct(
            String name,
            String description,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            TenureType tenureType,
            TenureStructure tenureStructure,
            Integer tenureValue,
            Integer minTenure,
            Integer maxTenure,
            RepaymentStructure repaymentStructure,
            Integer installmentCount,
            BillingCycleType billingCycleType) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.description = description;
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
        this.tenureType = tenureType;
        this.tenureStructure = tenureStructure;
        this.tenureValue = tenureValue;
        this.minTenure = minTenure;
        this.maxTenure = maxTenure;
        this.repaymentStructure = repaymentStructure;
        this.installmentCount = installmentCount;
        this.billingCycleType = billingCycleType;
    }

    public void addFee(ProductFee fee) {
        fees.add(fee);
        fee.setProduct(this);
    }

    public void replaceFees(List<ProductFee> newFees) {
        fees.clear();
        newFees.forEach(this::addFee);
    }

    public void deactivate() {
        this.active = false;
    }
}
