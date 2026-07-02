package com.lendingplatform.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CustomerTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    private Customer newCustomer() {
        return new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
    }

    @Test
    void acceptsConsolidatedBillingDayWithinRange() {
        Customer customer = newCustomer();
        customer.setConsolidatedBillingDay(28);

        Set<ConstraintViolation<Customer>> violations = validator.validate(customer);

        assertThat(violations).isEmpty();
    }

    @Test
    void acceptsNullConsolidatedBillingDay() {
        Customer customer = newCustomer();

        Set<ConstraintViolation<Customer>> violations = validator.validate(customer);

        assertThat(violations).isEmpty();
    }

    @Test
    void rejectsConsolidatedBillingDayAbove28() {
        Customer customer = newCustomer();
        customer.setConsolidatedBillingDay(31);

        Set<ConstraintViolation<Customer>> violations = validator.validate(customer);

        assertThat(violations).hasSize(1);
        assertThat(violations.iterator().next().getPropertyPath().toString())
                .isEqualTo("consolidatedBillingDay");
    }

    @Test
    void rejectsConsolidatedBillingDayBelow1() {
        Customer customer = newCustomer();
        customer.setConsolidatedBillingDay(0);

        Set<ConstraintViolation<Customer>> violations = validator.validate(customer);

        assertThat(violations).hasSize(1);
    }
}
