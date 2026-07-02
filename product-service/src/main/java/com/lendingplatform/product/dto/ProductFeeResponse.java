package com.lendingplatform.product.dto;

import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import java.math.BigDecimal;
import java.util.UUID;

public record ProductFeeResponse(
        UUID id,
        FeeType feeType,
        ChargeMode chargeMode,
        BigDecimal amount,
        BigDecimal rate,
        Integer daysAfterDue) {
}
