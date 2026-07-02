package com.lendingplatform.loan.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

public record DisburseLoanRequest(
        @NotNull UUID customerId,
        @NotNull UUID productId,
        @NotNull @Positive BigDecimal principalAmount,
        Integer tenureValue) {
}
