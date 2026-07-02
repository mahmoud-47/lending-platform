package com.lendingplatform.loan.dto;

import com.lendingplatform.loan.domain.RepaymentChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record RepaymentRequest(
        @NotNull @Positive BigDecimal amount, @NotBlank String reference, @NotNull RepaymentChannel channel) {
}
