package com.lendingplatform.loan.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.domain.ChargeMode;
import com.lendingplatform.loan.domain.FeeType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class FeeCalculationServiceTest {

    private final FeeCalculationService service = new FeeCalculationService();

    @Test
    void serviceFeeFlat() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.SERVICE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(100), null, null);

        assertThat(service.calculateServiceFee(fee, BigDecimal.valueOf(2000))).isEqualByComparingTo("100.0000");
    }

    @Test
    void serviceFeePercentage() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null);

        // 2000 * 2.5% = 50
        assertThat(service.calculateServiceFee(fee, BigDecimal.valueOf(2000))).isEqualByComparingTo("50.0000");
    }

    @Test
    void dailyFeeFlatAccruesPerDay() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.DAILY_FEE, ChargeMode.FLAT, BigDecimal.valueOf(5), null, null);

        BigDecimal result = service.calculateDailyFee(fee, BigDecimal.valueOf(2000), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 4));

        assertThat(result).isEqualByComparingTo("15.0000");
    }

    @Test
    void dailyFeeReturnsZeroForNonPositiveDays() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.DAILY_FEE, ChargeMode.FLAT, BigDecimal.valueOf(5), null, null);

        BigDecimal result = service.calculateDailyFee(fee, BigDecimal.valueOf(2000), LocalDate.of(2026, 1, 4), LocalDate.of(2026, 1, 1));

        assertThat(result).isEqualByComparingTo("0");
    }

    @Test
    void lateFeeWaivedWithinGracePeriod() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.LATE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(50), null, 5);

        BigDecimal result = service.calculateLateFee(
                fee, BigDecimal.valueOf(2050), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 3));

        assertThat(result).isEqualByComparingTo("0");
    }

    @Test
    void lateFeeAppliedAfterGracePeriodElapses() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.LATE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(50), null, 5);

        BigDecimal result = service.calculateLateFee(
                fee, BigDecimal.valueOf(2050), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 7));

        assertThat(result).isEqualByComparingTo("50.0000");
    }

    @Test
    void lateFeePercentageBasedOnOutstandingBalance() {
        ProductFeeResponse fee = new ProductFeeResponse(null, FeeType.LATE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(5), 3);

        BigDecimal result = service.calculateLateFee(
                fee, BigDecimal.valueOf(1000), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 10));

        assertThat(result).isEqualByComparingTo("50.0000");
    }
}
