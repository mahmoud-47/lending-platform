package com.lendingplatform.product.dto;

import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LoanProductResponse(
        UUID id,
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
        BillingCycleType billingCycleType,
        boolean active,
        List<ProductFeeResponse> fees,
        Instant createdAt,
        Instant updatedAt) {
}
