package com.lendingplatform.customer.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Mirrors the payload loan-service publishes to the loan.events exchange. Duplicated here
 * deliberately (no shared common-lib) so this service can evolve independently.
 */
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
        Instant eventTimestamp) {
}
