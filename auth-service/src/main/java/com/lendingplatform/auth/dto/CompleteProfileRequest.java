package com.lendingplatform.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;

public record CompleteProfileRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank String email,
        @NotBlank String phone,
        @NotBlank String nationalId,
        @NotNull @Past LocalDate dateOfBirth,
        @NotBlank String address) {
}
