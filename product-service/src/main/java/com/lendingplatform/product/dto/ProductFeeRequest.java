package com.lendingplatform.product.dto;

import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.ServiceFeeTiming;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record ProductFeeRequest(
        @NotNull FeeType feeType,
        @NotNull ChargeMode chargeMode,
        @Positive @DecimalMax(value = "1000000", message = "must not exceed 1,000,000") BigDecimal amount,
        @Positive @DecimalMax(value = "100", message = "must not exceed 100") BigDecimal rate,
        Integer daysAfterDue,
        ServiceFeeTiming serviceFeeTiming,
        @PositiveOrZero Integer daysAfterDisbursement,
        @PositiveOrZero Integer accrualGracePeriodDays,
        @Positive BigDecimal maxAccrualAmount) {
}
