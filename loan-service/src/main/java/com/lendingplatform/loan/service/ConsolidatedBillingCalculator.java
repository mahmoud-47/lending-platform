package com.lendingplatform.loan.service;

import java.time.LocalDate;
import org.springframework.stereotype.Service;

/**
 * Snaps a naturally-computed due date forward to the next occurrence of the customer's
 * consolidatedBillingDay - never earlier, so consolidation never shortens the loan's promised
 * tenure. See ARCHITECTURE.md "Consolidated Billing Due-Date Adjustment".
 */
@Service
public class ConsolidatedBillingCalculator {

    public LocalDate snapToConsolidatedDay(LocalDate naturalDueDate, int consolidatedBillingDay) {
        LocalDate candidate = naturalDueDate.withDayOfMonth(consolidatedBillingDay);
        return candidate.isBefore(naturalDueDate) ? candidate.plusMonths(1) : candidate;
    }
}
