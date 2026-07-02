package com.lendingplatform.loan.service;

import com.lendingplatform.loan.domain.Installment;
import com.lendingplatform.loan.domain.TenureType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Computes maturity dates and installment schedules. See ARCHITECTURE.md "Installment
 * Schedule" - the last installment absorbs both the date remainder and the money-rounding
 * remainder, so FLEXIBLE tenure never needs to be restricted from combining with INSTALLMENT.
 */
@Service
public class LoanScheduleService {

    public LocalDate computeMaturityDate(LocalDate disbursementDate, TenureType tenureType, int tenureValue) {
        return addTenure(disbursementDate, tenureType, tenureValue);
    }

    public List<Installment> generateInstallments(
            BigDecimal principal,
            BigDecimal totalServiceFee,
            LocalDate disbursementDate,
            TenureType tenureType,
            int tenureValue,
            int installmentCount) {
        int step = tenureValue / installmentCount;

        List<Installment> installments = new ArrayList<>(installmentCount);
        BigDecimal principalRunningTotal = BigDecimal.ZERO;
        BigDecimal feeRunningTotal = BigDecimal.ZERO;

        for (int i = 1; i < installmentCount; i++) {
            LocalDate dueDate = addTenure(disbursementDate, tenureType, step * i);
            BigDecimal installmentPrincipal = divide(principal, installmentCount);
            BigDecimal installmentFee = divide(totalServiceFee, installmentCount);

            principalRunningTotal = principalRunningTotal.add(installmentPrincipal);
            feeRunningTotal = feeRunningTotal.add(installmentFee);

            installments.add(new Installment(i, installmentPrincipal, installmentFee, dueDate));
        }

        LocalDate finalDueDate = addTenure(disbursementDate, tenureType, tenureValue);
        BigDecimal finalPrincipal = principal.subtract(principalRunningTotal);
        BigDecimal finalFee = totalServiceFee.subtract(feeRunningTotal);
        installments.add(new Installment(installmentCount, finalPrincipal, finalFee, finalDueDate));

        return installments;
    }

    private LocalDate addTenure(LocalDate start, TenureType tenureType, int amount) {
        return tenureType == TenureType.DAYS ? start.plusDays(amount) : start.plusMonths(amount);
    }

    private BigDecimal divide(BigDecimal amount, int count) {
        return amount.divide(BigDecimal.valueOf(count), 4, RoundingMode.HALF_UP);
    }
}
