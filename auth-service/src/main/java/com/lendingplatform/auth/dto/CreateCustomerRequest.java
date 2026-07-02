package com.lendingplatform.auth.dto;

import java.time.LocalDate;

public record CreateCustomerRequest(
        String firstName,
        String lastName,
        String email,
        String phone,
        String nationalId,
        LocalDate dateOfBirth,
        String address) {
}
