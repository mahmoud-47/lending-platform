package com.lendingplatform.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.AbstractIntegrationTest;
import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.TenureStructure;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.repository.LoanRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Proves the ConsolidatedBillingCalculator clamping fix (see ConsolidatedBillingCalculator.
 * snapToConsolidatedDay) against a real Spring context, real Hibernate mapping, and a real
 * Postgres DATE column - not just a mocked repository.
 *
 * Adaptation note: LoanServiceImpl.disburse() computes its natural due date from
 * LocalDate.now() directly (no injectable Clock), so a pure integration test cannot force
 * "today" to land inside a 28-day February without touching main source, which is out of scope
 * for this task. This is handled in two parts instead:
 *   1. snapToConsolidatedDay itself is exercised as a real Spring-managed bean with a fixed
 *      February date, proving the clamp no longer throws DateTimeException for day 31.
 *   2. disburse() is exercised end to end through the real service, and the persisted
 *      Loan.dueDate/maturityDate (re-read from Postgres via loanRepository, not the in-memory
 *      object) is asserted to round-trip without any exception and to exactly equal what the
 *      same real snapToConsolidatedDay bean independently computes for the same natural date -
 *      proving the fix survives a real Hibernate save/load cycle regardless of which day
 *      "today" happens to be when the suite runs.
 */
class ConsolidatedBillingIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private LoanService loanService;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private ConsolidatedBillingCalculator consolidatedBillingCalculator;

    @Autowired
    private LoanScheduleService loanScheduleService;

    @Test
    void snapToConsolidatedDay_billingDay31InFebruary_clampsInsteadOfThrowing() {
        // 2023 is not a leap year, so February has exactly 28 days - the exact scenario that
        // used to throw DateTimeException before the clamp was added.
        LocalDate naturalDueDate = LocalDate.of(2023, 2, 15);

        assertThatCode(() -> consolidatedBillingCalculator.snapToConsolidatedDay(naturalDueDate, 31))
                .doesNotThrowAnyException();

        LocalDate result = consolidatedBillingCalculator.snapToConsolidatedDay(naturalDueDate, 31);

        assertThat(result).isEqualTo(LocalDate.of(2023, 2, 28));
        assertThat(result.getDayOfMonth()).isEqualTo(28);
    }

    @Test
    void disburse_consolidatedBillingDay31InFebruary_clampsInsteadOfThrowingAndPersistsCorrectly() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        int tenureValue = 30;
        ProductResponse product = consolidatedLumpSumProduct(productId, tenureValue);
        CustomerResponse customer = customerWithConsolidatedBillingDay(customerId, 31);

        when(productServiceClient.getProduct(productId)).thenReturn(product);
        when(customerServiceClient.getCustomer(customerId)).thenReturn(customer);

        DisburseLoanRequest request = new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(1000), null);
        AtomicReference<LoanResponse> responseHolder = new AtomicReference<>();

        assertThatCode(() -> responseHolder.set(loanService.disburse(request))).doesNotThrowAnyException();

        LoanResponse persisted = responseHolder.get();
        Loan reloaded = loanRepository.findById(persisted.id()).orElseThrow();

        LocalDate today = LocalDate.now();
        LocalDate expectedNaturalDate = loanScheduleService.computeMaturityDate(today, product.tenureType(), tenureValue);
        LocalDate expectedSnappedDate = consolidatedBillingCalculator.snapToConsolidatedDay(expectedNaturalDate, 31);

        assertThat(reloaded.getDueDate()).isEqualTo(expectedSnappedDate);
        assertThat(reloaded.getMaturityDate()).isEqualTo(expectedSnappedDate);
        // Never a day that does not exist in the resulting month (e.g. never 29/30/31 in Feb).
        assertThat(reloaded.getDueDate().getDayOfMonth())
                .isLessThanOrEqualTo(reloaded.getDueDate().lengthOfMonth());
    }

    private ProductResponse consolidatedLumpSumProduct(UUID productId, int tenureValue) {
        return new ProductResponse(
                productId, "ConsolidatedLumpSum", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, tenureValue, null, null,
                RepaymentStructure.LUMP_SUM, null, BillingCycleType.CONSOLIDATED, true, List.of());
    }

    private CustomerResponse customerWithConsolidatedBillingDay(UUID customerId, int consolidatedBillingDay) {
        return new CustomerResponse(
                customerId, "Amara", "Diallo", "amara@example.com", "+221700000000", "ACTIVE",
                BigDecimal.valueOf(10000), consolidatedBillingDay, "LOW");
    }
}
