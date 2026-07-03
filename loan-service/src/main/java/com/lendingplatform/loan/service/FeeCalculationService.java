package com.lendingplatform.loan.service;

import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.domain.ChargeMode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

/**
 * Implements the service/daily/late fee formulas. All results are rounded HALF_UP to 4 decimal
 * places, matching the NUMERIC(19,4) columns.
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
     * Overload that additionally honors fee.accrualGracePeriodDays() - mirrors how
     * calculateLateFee() already handles daysAfterDue: returns ZERO if the grace period (measured
     * from the loan's due date, via daysOverdue) has not yet elapsed. A null/zero grace period
     * behaves exactly like the grace-period-free overload above.
     */
    public BigDecimal calculateDailyFee(
            ProductFeeResponse fee, BigDecimal principal, LocalDate fromDate, LocalDate toDate, long daysOverdue) {
        Integer gracePeriodDays = fee.accrualGracePeriodDays();
        if (gracePeriodDays != null && daysOverdue <= gracePeriodDays) {
            return BigDecimal.ZERO;
        }
        return calculateDailyFee(fee, principal, fromDate, toDate);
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
