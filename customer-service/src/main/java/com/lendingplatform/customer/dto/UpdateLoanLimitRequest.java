package com.lendingplatform.customer.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record UpdateLoanLimitRequest(
        @NotNull @PositiveOrZero @DecimalMax(value = "100000000", message = "must not exceed 100,000,000")
        BigDecimal loanLimit) {
}
