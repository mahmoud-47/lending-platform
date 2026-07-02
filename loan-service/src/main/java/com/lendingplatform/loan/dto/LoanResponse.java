package com.lendingplatform.loan.dto;

import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record LoanResponse(
        UUID id,
        String loanRef,
        UUID customerId,
        UUID productId,
        BigDecimal principalAmount,
        BigDecimal outstandingBalance,
        LoanStatus status,
        RepaymentStructure repaymentStructure,
        BillingCycleType billingCycleType,
        TenureType tenureType,
        Integer tenureValue,
        Instant disbursedAt,
        LocalDate maturityDate,
        LocalDate dueDate,
        List<InstallmentResponse> installments) {
}
