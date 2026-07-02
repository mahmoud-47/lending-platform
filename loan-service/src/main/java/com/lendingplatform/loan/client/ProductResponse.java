package com.lendingplatform.loan.client;

import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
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
        List<ProductFeeResponse> fees) {
}
