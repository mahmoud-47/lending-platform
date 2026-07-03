package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.client.TenureStructure;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.messaging.LoanEventMessage;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.messaging.LoanEventType;
import com.lendingplatform.loan.repository.LoanRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class DueDateReminderJobTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private ProductServiceClient productServiceClient;

    @Mock
    private CustomerServiceClient customerServiceClient;

    @Mock
    private LoanEventPublisher loanEventPublisher;

    private DueDateReminderJob job;

    @BeforeEach
    void setUp() {
        job = new DueDateReminderJob();
        ReflectionTestUtils.setField(job, "loanRepository", loanRepository);
        ReflectionTestUtils.setField(job, "productServiceClient", productServiceClient);
        ReflectionTestUtils.setField(job, "customerServiceClient", customerServiceClient);
        ReflectionTestUtils.setField(job, "loanEventPublisher", loanEventPublisher);
    }

    private Loan openLoan(LocalDate dueDate) {
        return new Loan(
                "LN-" + UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                RepaymentStructure.LUMP_SUM, BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, Instant.now(), dueDate);
    }

    private ProductResponse product(UUID productId) {
        return new ProductResponse(
                productId, "TestProduct", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null,
                RepaymentStructure.LUMP_SUM, null, BillingCycleType.INDIVIDUAL, true, List.of());
    }

    private CustomerResponse customer(UUID id) {
        return new CustomerResponse(id, "Jane", "Doe", "jane@example.com", "+221700000000", "ACTIVE", BigDecimal.valueOf(10000), null, "LOW");
    }

    @Test
    void doExecute_publishesReminderForLoansDueInThreeAndOneDays() {
        LocalDate today = LocalDate.now();
        Loan loanDueIn3 = openLoan(today.plusDays(3));
        Loan loanDueIn1 = openLoan(today.plusDays(1));
        when(loanRepository.findByStatusAndDueDate(LoanStatus.OPEN, today.plusDays(3))).thenReturn(List.of(loanDueIn3));
        when(loanRepository.findByStatusAndDueDate(LoanStatus.OPEN, today.plusDays(1))).thenReturn(List.of(loanDueIn1));
        when(productServiceClient.getProduct(any())).thenAnswer(inv -> product(inv.getArgument(0)));
        when(customerServiceClient.getCustomer(any())).thenAnswer(inv -> customer(inv.getArgument(0)));

        SweepResult result = job.doExecute();

        assertThat(result.processed()).isEqualTo(2);
        assertThat(result.failed()).isEqualTo(0);
        ArgumentCaptor<LoanEventMessage> captor = ArgumentCaptor.forClass(LoanEventMessage.class);
        verify(loanEventPublisher, times(2)).publish(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(event -> assertThat(event.eventType()).isEqualTo(LoanEventType.PAYMENT_DUE));
    }

    @Test
    void doExecute_countsFailedWhenProductLookupThrowsButContinuesProcessing() {
        LocalDate today = LocalDate.now();
        Loan loanOk = openLoan(today.plusDays(3));
        Loan loanFails = openLoan(today.plusDays(3));
        when(loanRepository.findByStatusAndDueDate(LoanStatus.OPEN, today.plusDays(3))).thenReturn(List.of(loanOk, loanFails));
        when(loanRepository.findByStatusAndDueDate(LoanStatus.OPEN, today.plusDays(1))).thenReturn(List.of());
        when(productServiceClient.getProduct(loanOk.getProductId())).thenReturn(product(loanOk.getProductId()));
        when(productServiceClient.getProduct(loanFails.getProductId())).thenThrow(new RuntimeException("product service down"));
        when(customerServiceClient.getCustomer(loanOk.getCustomerId())).thenReturn(customer(loanOk.getCustomerId()));

        SweepResult result = job.doExecute();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(1);
        verify(loanEventPublisher, times(1)).publish(any());
    }
}
