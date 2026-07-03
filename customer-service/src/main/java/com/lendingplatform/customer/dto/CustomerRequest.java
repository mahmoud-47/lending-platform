package com.lendingplatform.customer.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CustomerRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank @Email String email,
        @NotBlank String phone,
        @NotBlank String nationalId,
        @NotNull @Past LocalDate dateOfBirth,
        @NotBlank String address,
        @PositiveOrZero @DecimalMax(value = "100000000", message = "must not exceed 100,000,000") BigDecimal loanLimit) {
}
