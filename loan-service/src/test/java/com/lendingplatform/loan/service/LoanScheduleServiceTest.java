package com.lendingplatform.loan.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lendingplatform.loan.domain.Installment;
import com.lendingplatform.loan.domain.TenureType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class LoanScheduleServiceTest {

    private final LoanScheduleService service = new LoanScheduleService();

    @Test
    void sevenMonthTenureThreeInstallments_lastAbsorbsDateRemainder() {
        LocalDate disbursement = LocalDate.of(2026, 1, 1);

        List<Installment> installments = service.generateInstallments(
                BigDecimal.valueOf(10000), BigDecimal.ZERO, disbursement, TenureType.MONTHS, 7, 3);

        assertThat(installments).hasSize(3);
        assertThat(installments.get(0).getDueDate()).isEqualTo(LocalDate.of(2026, 3, 1)); // +2
        assertThat(installments.get(1).getDueDate()).isEqualTo(LocalDate.of(2026, 5, 1)); // +4
        assertThat(installments.get(2).getDueDate()).isEqualTo(LocalDate.of(2026, 8, 1)); // +7, not +6
    }

    @Test
    void principalSplitAbsorbsRoundingRemainderInLastInstallment() {
        List<Installment> installments = service.generateInstallments(
                BigDecimal.valueOf(10000), BigDecimal.ZERO, LocalDate.of(2026, 1, 1), TenureType.MONTHS, 6, 3);

        assertThat(installments.get(0).getPrincipalAmount()).isEqualByComparingTo("3333.3333");
        assertThat(installments.get(1).getPrincipalAmount()).isEqualByComparingTo("3333.3333");
        assertThat(installments.get(2).getPrincipalAmount()).isEqualByComparingTo("3333.3334");

        BigDecimal sum = installments.stream().map(Installment::getPrincipalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sum).isEqualByComparingTo("10000");
    }

    @Test
    void installmentNumbersAreSequential() {
        List<Installment> installments = service.generateInstallments(
                BigDecimal.valueOf(9000), BigDecimal.ZERO, LocalDate.of(2026, 1, 1), TenureType.MONTHS, 6, 3);

        assertThat(installments).extracting(Installment::getInstallmentNumber).containsExactly(1, 2, 3);
    }

    @Test
    void maturityDateForDaysTenure() {
        LocalDate maturity = service.computeMaturityDate(LocalDate.of(2026, 1, 1), TenureType.DAYS, 30);

        assertThat(maturity).isEqualTo(LocalDate.of(2026, 1, 31));
    }

    @Test
    void maturityDateForMonthsTenure() {
        LocalDate maturity = service.computeMaturityDate(LocalDate.of(2026, 1, 1), TenureType.MONTHS, 6);

        assertThat(maturity).isEqualTo(LocalDate.of(2026, 7, 1));
    }

    @Test
    void hundredDayTenureThreeInstallments_lastAbsorbsDayRemainder() {
        List<Installment> installments = service.generateInstallments(
                BigDecimal.valueOf(3000), BigDecimal.ZERO, LocalDate.of(2026, 1, 1), TenureType.DAYS, 100, 3);

        assertThat(installments.get(0).getDueDate()).isEqualTo(LocalDate.of(2026, 1, 1).plusDays(33));
        assertThat(installments.get(1).getDueDate()).isEqualTo(LocalDate.of(2026, 1, 1).plusDays(66));
        assertThat(installments.get(2).getDueDate()).isEqualTo(LocalDate.of(2026, 1, 1).plusDays(100));
    }
}
