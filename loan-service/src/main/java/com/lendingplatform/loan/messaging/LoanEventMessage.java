package com.lendingplatform.loan.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record LoanEventMessage(
        LoanEventType eventType,
        UUID loanId,
        String loanRef,
        UUID customerId,
        String customerName,
        String customerEmail,
        String customerPhone,
        UUID productId,
        String productName,
        BigDecimal principalAmount,
        BigDecimal outstandingBalance,
        BigDecimal repaymentAmount,
        LocalDate dueDate,
        Instant eventTimestamp,
        String customerRiskBand) {
}
