package com.lendingplatform.loan.service;

import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.domain.ChargeMode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

/**
 * Implements the fee formulas documented in ARCHITECTURE.md "Fee Calculation Logic". All
 * results are rounded HALF_UP to 4 decimal places, matching the NUMERIC(19,4) columns.
 */
@Service
public class FeeCalculationService {

    private static final int SCALE = 4;

    public BigDecimal calculateServiceFee(ProductFeeResponse fee, BigDecimal principal) {
        return fee.chargeMode() == ChargeMode.FLAT
                ? round(fee.amount())
                : round(principal.multiply(fee.rate()).divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP));
    }

    public BigDecimal calculateDailyFee(ProductFeeResponse fee, BigDecimal principal, LocalDate fromDate, LocalDate toDate) {
        long days = ChronoUnit.DAYS.between(fromDate, toDate);
        if (days <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal daysMultiplier = BigDecimal.valueOf(days);
        return fee.chargeMode() == ChargeMode.FLAT
                ? round(fee.amount().multiply(daysMultiplier))
                : round(principal.multiply(fee.rate())
                        .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP)
                        .multiply(daysMultiplier));
    }

    /**
     * Returns ZERO if the grace period (fee.daysAfterDue()) has not yet elapsed.
     */
    public BigDecimal calculateLateFee(ProductFeeResponse fee, BigDecimal outstandingBalance, LocalDate dueDate, LocalDate assessmentDate) {
        long daysPastDue = ChronoUnit.DAYS.between(dueDate, assessmentDate);
        if (daysPastDue <= fee.daysAfterDue()) {
            return BigDecimal.ZERO;
        }
        return fee.chargeMode() == ChargeMode.FLAT
                ? round(fee.amount())
                : round(outstandingBalance.multiply(fee.rate()).divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP));
    }

    private BigDecimal round(BigDecimal value) {
        return value.setScale(SCALE, RoundingMode.HALF_UP);
    }
}
