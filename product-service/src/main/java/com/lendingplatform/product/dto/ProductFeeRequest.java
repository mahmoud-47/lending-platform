package com.lendingplatform.product.dto;

import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ProductFeeRequest(
        @NotNull FeeType feeType,
        @NotNull ChargeMode chargeMode,
        BigDecimal amount,
        BigDecimal rate,
        Integer daysAfterDue) {
}
