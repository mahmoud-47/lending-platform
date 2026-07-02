package com.lendingplatform.product.dto;

import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

public record LoanProductRequest(
        @NotBlank String name,
        String description,
        @NotNull @Positive BigDecimal minAmount,
        @NotNull @Positive BigDecimal maxAmount,
        @NotNull TenureType tenureType,
        @NotNull TenureStructure tenureStructure,
        Integer tenureValue,
        Integer minTenure,
        Integer maxTenure,
        @NotNull RepaymentStructure repaymentStructure,
        Integer installmentCount,
        @NotNull BillingCycleType billingCycleType,
        @NotEmpty @Valid List<ProductFeeRequest> fees) {
}
