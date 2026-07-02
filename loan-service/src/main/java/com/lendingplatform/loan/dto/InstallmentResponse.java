package com.lendingplatform.loan.dto;

import com.lendingplatform.loan.domain.InstallmentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record InstallmentResponse(
        UUID id,
        int installmentNumber,
        BigDecimal principalAmount,
        BigDecimal feeAmount,
        BigDecimal totalDue,
        BigDecimal amountPaid,
        LocalDate dueDate,
        Instant paidAt,
        InstallmentStatus status) {
}
