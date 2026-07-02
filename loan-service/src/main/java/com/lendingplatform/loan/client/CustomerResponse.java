package com.lendingplatform.loan.client;

import java.math.BigDecimal;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String status,
        BigDecimal loanLimit,
        Integer consolidatedBillingDay) {

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public String fullName() {
        return firstName + " " + lastName;
    }
}
