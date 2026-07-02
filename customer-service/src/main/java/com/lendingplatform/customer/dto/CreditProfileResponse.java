package com.lendingplatform.customer.dto;

import com.lendingplatform.customer.domain.RiskBand;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditProfileResponse(
        UUID customerId,
        int totalLoansCount,
        int activeLoansCount,
        int defaultCount,
        BigDecimal totalRepaidAmount,
        int creditScore,
        RiskBand riskBand,
        Instant lastEvaluatedAt) {
}
