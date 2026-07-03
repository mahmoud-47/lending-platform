package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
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
import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.domain.SweepRunStatus;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.messaging.LoanEventMessage;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.messaging.LoanEventType;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.repository.SweepRunRepository;
import com.lendingplatform.loan.statemachine.LoanStateMachine;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class WriteOffSweepJobTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private ProductServiceClient productServiceClient;

    @Mock
    private CustomerServiceClient customerServiceClient;

    @Mock
    private LoanEventPublisher loanEventPublisher;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private SweepRunRepository sweepRunRepository;

    @Mock
    private JobExecutionContext context;

    @Mock
    private Scheduler scheduler;

    @Mock
    private JobDetail jobDetail;

    private WriteOffSweepJob job;

    @BeforeEach
    void setUp() {
        job = new WriteOffSweepJob();
        ReflectionTestUtils.setField(job, "loanRepository", loanRepository);
        ReflectionTestUtils.setField(job, "productServiceClient", productServiceClient);
        ReflectionTestUtils.setField(job, "customerServiceClient", customerServiceClient);
        ReflectionTestUtils.setField(job, "loanStateMachine", new LoanStateMachine());
        ReflectionTestUtils.setField(job, "loanEventPublisher", loanEventPublisher);
        ReflectionTestUtils.setField(job, "transactionTemplate", transactionTemplate);
        ReflectionTestUtils.setField(job, "writeOffAfterDays", 90L);
        ReflectionTestUtils.setField(job, "sweepRunRepository", sweepRunRepository);
        ReflectionTestUtils.setField(job, "retryDelayMinutes", 5L);
        ReflectionTestUtils.setField(job, "maxAttempts", 3);

        lenient().doAnswer(inv -> {
            Consumer<TransactionStatus> consumer = inv.getArgument(0);
            consumer.accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        lenient().when(loanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(sweepRunRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Loan overdueLoan() {
        Loan loan = new Loan(
                "LN-" + UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                RepaymentStructure.LUMP_SUM, BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30,
                Instant.now(), LocalDate.now().minusDays(120));
        new LoanStateMachine().transition(loan, LoanStatus.OVERDUE);
        return loan;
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
    void doExecute_writesOffLoanPastCutoff() {
        Loan loan = overdueLoan();
        when(loanRepository.findByStatusAndOverdueAtBefore(eq(LoanStatus.OVERDUE), any(Instant.class))).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(productServiceClient.getProduct(loan.getProductId())).thenReturn(product(loan.getProductId()));
        when(customerServiceClient.getCustomer(loan.getCustomerId())).thenReturn(customer(loan.getCustomerId()));

        SweepResult result = job.doExecute();

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.WRITTEN_OFF);
        assertThat(loan.getWrittenOffAt()).isNotNull();
        assertThat(result.processed()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(0);
        ArgumentCaptor<LoanEventMessage> captor = ArgumentCaptor.forClass(LoanEventMessage.class);
        verify(loanEventPublisher).publish(captor.capture());
        assertThat(captor.getValue().eventType()).isEqualTo(LoanEventType.LOAN_WRITTEN_OFF);
        verify(loanRepository).save(loan);
    }

    @Test
    void doExecute_skipsLoanNoLongerOverdue() {
        Loan loan = overdueLoan();
        new LoanStateMachine().transition(loan, LoanStatus.CLOSED);
        when(loanRepository.findByStatusAndOverdueAtBefore(eq(LoanStatus.OVERDUE), any(Instant.class))).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));

        SweepResult result = job.doExecute();

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.CLOSED);
        assertThat(result.processed()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(0);
        verify(loanEventPublisher, never()).publish(any());
        verify(loanRepository, never()).save(any());
        verify(productServiceClient, never()).getProduct(any());
    }

    @Test
    void execute_countsFailedLoanWhenLookupFails() throws Exception {
        Loan loan = overdueLoan();
        when(loanRepository.findByStatusAndOverdueAtBefore(eq(LoanStatus.OVERDUE), any(Instant.class))).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.empty());
        when(context.getMergedJobDataMap()).thenReturn(new JobDataMap());
        when(context.getScheduler()).thenReturn(scheduler);
        when(context.getJobDetail()).thenReturn(jobDetail);
        when(jobDetail.getKey()).thenReturn(JobKey.jobKey("writeOffSweep"));

        job.execute(context);

        // Regression: a loan-level failure must fail the whole run and schedule a retry, not be
        // silently recorded as COMPLETED (see AbstractSweepJob.execute()).
        ArgumentCaptor<SweepRun> captor = ArgumentCaptor.forClass(SweepRun.class);
        verify(sweepRunRepository, times(2)).save(captor.capture());
        SweepRun failed = captor.getAllValues().get(1);
        assertThat(failed.getStatus()).isEqualTo(SweepRunStatus.FAILED);
        assertThat(failed.getLoansProcessed()).isEqualTo(0);
        assertThat(failed.getLoansFailed()).isEqualTo(1);
        verify(scheduler).scheduleJob(any(Trigger.class));
    }
}
