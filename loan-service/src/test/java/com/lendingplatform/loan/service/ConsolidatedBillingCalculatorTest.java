package com.lendingplatform.loan.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ConsolidatedBillingCalculatorTest {

    private final ConsolidatedBillingCalculator calculator = new ConsolidatedBillingCalculator();

    @Test
    void snapsForwardWhenNaturalDateIsBeforeAnchorDayInSameMonth() {
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2026, 4, 3), 25);

        assertThat(result).isEqualTo(LocalDate.of(2026, 4, 25));
    }

    @Test
    void snapsToNextMonthWhenNaturalDateIsAfterAnchorDayInSameMonth() {
        // natural due date April 28, anchor day 25 -> must not move backward to April 25
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2026, 4, 28), 25);

        assertThat(result).isEqualTo(LocalDate.of(2026, 5, 25));
    }

    @Test
    void staysOnSameDateWhenItAlreadyMatchesTheAnchor() {
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2026, 5, 25), 25);

        assertThat(result).isEqualTo(LocalDate.of(2026, 5, 25));
    }

    @Test
    void neverProducesADateBeforeTheNaturalDueDate() {
        LocalDate natural = LocalDate.of(2026, 4, 28);

        LocalDate result = calculator.snapToConsolidatedDay(natural, 25);

        assertThat(result).isAfterOrEqualTo(natural);
    }

    /**
     * Regression test: an anchor day of 29-31 used to throw DateTimeException in a short month
     * (LocalDate.withDayOfMonth rejects an invalid day rather than clamping). 2026 is not a leap
     * year, so February has only 28 days.
     */
    @Test
    void clampsAnchorDay31ToLastDayOfFebruaryInNonLeapYear() {
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2026, 2, 5), 31);

        assertThat(result).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void clampsAnchorDay31ToLastDayOfFebruaryInLeapYear() {
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2028, 2, 5), 31);

        assertThat(result).isEqualTo(LocalDate.of(2028, 2, 29));
    }

    @Test
    void clampsAnchorDay30ToLastDayOfFebruary() {
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2026, 2, 5), 30);

        assertThat(result).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void doesNotClampWhenAnchorDayIsValidForTheMonth() {
        LocalDate result = calculator.snapToConsolidatedDay(LocalDate.of(2026, 1, 5), 31);

        assertThat(result).isEqualTo(LocalDate.of(2026, 1, 31));
    }
}
