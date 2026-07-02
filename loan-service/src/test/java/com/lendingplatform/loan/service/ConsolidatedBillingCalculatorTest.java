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
}
