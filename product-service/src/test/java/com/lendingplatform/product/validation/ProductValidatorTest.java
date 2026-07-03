package com.lendingplatform.product.validation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.exception.BusinessRuleException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProductValidatorTest {

    private final ProductValidator validator = new ProductValidator();

    private LoanProductRequest baseRequest(
            TenureStructure tenureStructure,
            Integer tenureValue,
            Integer minTenure,
            Integer maxTenure,
            RepaymentStructure repaymentStructure,
            Integer installmentCount,
            List<ProductFeeRequest> fees) {
        return new LoanProductRequest(
                "QuickLoan30D",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                tenureStructure,
                tenureValue,
                minTenure,
                maxTenure,
                repaymentStructure,
                installmentCount,
                BillingCycleType.INDIVIDUAL,
                fees);
    }

    private ProductFeeRequest serviceFee() {
        return new ProductFeeRequest(
                FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null, null, null);
    }

    @Test
    void acceptsValidFixedLumpSumProduct() {
        LoanProductRequest request =
                baseRequest(TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee()));

        assertThatCode(() -> validator.validate(request)).doesNotThrowAnyException();
    }

    @Test
    void rejectsMinAmountGreaterThanMaxAmount() {
        LoanProductRequest request = new LoanProductRequest(
                "Bad", null, BigDecimal.valueOf(6000), BigDecimal.valueOf(5000), TenureType.DAYS,
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL, List.of(serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsFixedTenureWithoutTenureValue() {
        LoanProductRequest request =
                baseRequest(TenureStructure.FIXED, null, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsFlexibleTenureWithoutRange() {
        LoanProductRequest request =
                baseRequest(TenureStructure.FLEXIBLE, null, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsFlexibleTenureWithMinGreaterThanMax() {
        LoanProductRequest request =
                baseRequest(TenureStructure.FLEXIBLE, null, 90, 30, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void acceptsFlexibleTenureWithInstallments() {
        LoanProductRequest request = baseRequest(
                TenureStructure.FLEXIBLE, null, 30, 90, RepaymentStructure.INSTALLMENT, 3, List.of(serviceFee()));

        assertThatCode(() -> validator.validate(request)).doesNotThrowAnyException();
    }

    @Test
    void rejectsInstallmentCountBelowTwo() {
        LoanProductRequest request =
                baseRequest(TenureStructure.FIXED, 90, null, null, RepaymentStructure.INSTALLMENT, 1, List.of(serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsFixedTenureShorterThanInstallmentCount() {
        LoanProductRequest request =
                baseRequest(TenureStructure.FIXED, 2, null, null, RepaymentStructure.INSTALLMENT, 3, List.of(serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsDuplicateFeeTypes() {
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                List.of(serviceFee(), serviceFee()));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsFlatFeeWithoutAmount() {
        ProductFeeRequest badFee =
                new ProductFeeRequest(FeeType.DAILY_FEE, ChargeMode.FLAT, null, null, null, null, null, null, null);
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee(), badFee));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsFlatFeeWithRateAlsoSet() {
        ProductFeeRequest badFee = new ProductFeeRequest(
                FeeType.DAILY_FEE, ChargeMode.FLAT, BigDecimal.TEN, BigDecimal.ONE, null, null, null, null, null);
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee(), badFee));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsPercentageFeeWithoutRate() {
        ProductFeeRequest badFee = new ProductFeeRequest(
                FeeType.DAILY_FEE, ChargeMode.PERCENTAGE, null, null, null, null, null, null, null);
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee(), badFee));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsLateFeeWithoutGracePeriod() {
        ProductFeeRequest badFee = new ProductFeeRequest(
                FeeType.LATE_FEE, ChargeMode.FLAT, BigDecimal.TEN, null, null, null, null, null, null);
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee(), badFee));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsGracePeriodOnNonLateFee() {
        ProductFeeRequest badFee = new ProductFeeRequest(
                FeeType.DAILY_FEE, ChargeMode.FLAT, BigDecimal.TEN, null, 5, null, null, null, null);
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null, List.of(serviceFee(), badFee));

        assertThatThrownBy(() -> validator.validate(request)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void acceptsFullyConfiguredThreeFeeProduct() {
        ProductFeeRequest dailyFee = new ProductFeeRequest(
                FeeType.DAILY_FEE, ChargeMode.FLAT, BigDecimal.valueOf(5), null, null, null, null, null, null);
        ProductFeeRequest lateFee = new ProductFeeRequest(
                FeeType.LATE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(50), null, 5, null, null, null, null);
        LoanProductRequest request = baseRequest(
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                List.of(serviceFee(), dailyFee, lateFee));

        assertThatCode(() -> validator.validate(request)).doesNotThrowAnyException();
    }
}
