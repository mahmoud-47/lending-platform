package com.lendingplatform.loan.client;

import com.lendingplatform.loan.domain.ChargeMode;
import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.ServiceFeeTiming;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductFeeResponse(
        UUID id,
        FeeType feeType,
        ChargeMode chargeMode,
        BigDecimal amount,
        BigDecimal rate,
        Integer daysAfterDue,
        ServiceFeeTiming serviceFeeTiming,
        Integer daysAfterDisbursement,
        Integer accrualGracePeriodDays,
        BigDecimal maxAccrualAmount) {
}
