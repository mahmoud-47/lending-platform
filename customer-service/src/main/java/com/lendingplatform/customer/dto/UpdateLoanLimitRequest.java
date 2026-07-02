package com.lendingplatform.customer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record UpdateLoanLimitRequest(@NotNull @PositiveOrZero BigDecimal loanLimit) {
}
