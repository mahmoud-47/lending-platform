package com.lendingplatform.notification.messaging;

import com.lendingplatform.notification.domain.RiskBand;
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
        RiskBand customerRiskBand) {
}
