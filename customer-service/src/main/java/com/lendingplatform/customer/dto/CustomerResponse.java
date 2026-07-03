package com.lendingplatform.customer.dto;

import com.lendingplatform.customer.domain.CustomerStatus;
import com.lendingplatform.customer.domain.RiskBand;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        String nationalId,
        LocalDate dateOfBirth,
        String address,
        CustomerStatus status,
        BigDecimal loanLimit,
        Integer consolidatedBillingDay,
        RiskBand riskBand) {
}
