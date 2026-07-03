package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.AbstractIntegrationTest;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.domain.SweepRunStatus;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.repository.LoanFeeRecordRepository;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.repository.SweepRunRepository;
import com.lendingplatform.loan.service.FeeCalculationService;
import com.lendingplatform.loan.statemachine.LoanStateMachine;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.Trigger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Proves the AbstractSweepJob retry fix (see AbstractSweepJob.execute()) against a real Spring
 * context, real Hibernate/Postgres persistence, and real TransactionTemplate rollback semantics -
 * none of which a mock-based test can exercise.
 *
 * The job is constructed the same way Quartz does in production - via its no-arg constructor,
 * with dependencies pushed in afterwards - mirroring the existing OverdueSweepJobTest/
 * AbstractSweepJobTest pattern exactly, except every dependency here is a real bean pulled from
 * the live Spring context (backed by the real Testcontainers Postgres and RabbitMQ), other than
 * ProductServiceClient/CustomerServiceClient which stay mocked as inherited from
 * AbstractIntegrationTest.
 */
@ExtendWith(MockitoExtension.class)
class OverdueSweepJobIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private LoanFeeRecordRepository loanFeeRecordRepository;

    @Autowired
    private FeeCalculationService feeCalculationService;

    @Autowired
    private LoanStateMachine loanStateMachine;

    @Autowired
    private LoanEventPublisher loanEventPublisher;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private SweepRunRepository sweepRunRepository;

    @Value("${app.sweep.retry-delay-minutes}")
    private long retryDelayMinutes;

    @Value("${app.sweep.max-attempts}")
    private int maxAttempts;

    @Mock
    private JobExecutionContext context;

    @Mock
    private Scheduler scheduler;

    @Mock
    private JobDetail jobDetail;

    @Test
    void execute_allLoansFailProcessing_persistsFailedRunAndSchedulesRetry() throws Exception {
        LocalDate today = LocalDate.now();
        Loan loan = new Loan(
                "LN-" + UUID.randomUUID().toString().substring(0, 8),
                UUID.randomUUID(),
                UUID.randomUUID(),
                BigDecimal.valueOf(1000),
                RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL,
                TenureType.DAYS,
                30,
                Instant.now(),
                today.minusDays(5));
        loanRepository.saveAndFlush(loan);

        // Simulate a downstream failure: every loan candidate fails inside processLoan() because
        // the product lookup blows up, so doExecute() should report every candidate as failed.
        when(productServiceClient.getProduct(loan.getProductId())).thenThrow(new RuntimeException("product-service unavailable"));

        when(context.getMergedJobDataMap()).thenReturn(new JobDataMap());
        when(context.getScheduler()).thenReturn(scheduler);
        when(context.getJobDetail()).thenReturn(jobDetail);
        when(jobDetail.getKey()).thenReturn(JobKey.jobKey("overdueSweepJob"));

        OverdueSweepJob job = new OverdueSweepJob();
        ReflectionTestUtils.setField(job, "loanRepository", loanRepository);
        ReflectionTestUtils.setField(job, "loanFeeRecordRepository", loanFeeRecordRepository);
        ReflectionTestUtils.setField(job, "productServiceClient", productServiceClient);
        ReflectionTestUtils.setField(job, "customerServiceClient", customerServiceClient);
        ReflectionTestUtils.setField(job, "feeCalculationService", feeCalculationService);
        ReflectionTestUtils.setField(job, "loanStateMachine", loanStateMachine);
        ReflectionTestUtils.setField(job, "loanEventPublisher", loanEventPublisher);
        ReflectionTestUtils.setField(job, "transactionTemplate", transactionTemplate);
        ReflectionTestUtils.setField(job, "sweepRunRepository", sweepRunRepository);
        ReflectionTestUtils.setField(job, "retryDelayMinutes", retryDelayMinutes);
        ReflectionTestUtils.setField(job, "maxAttempts", maxAttempts);

        job.execute(context);

        SweepRun run = sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("OVERDUE_SWEEP").orElseThrow();
        assertThat(run.getStatus()).isEqualTo(SweepRunStatus.FAILED);
        assertThat(run.getLoansFailed()).isGreaterThanOrEqualTo(1);
        assertThat(run.getLoansProcessed()).isEqualTo(0);

        verify(scheduler).scheduleJob(any(Trigger.class));

        // The transaction wrapping processLoan() must have rolled back entirely: the in-memory
        // OVERDUE transition made before the product-service call blew up must not have leaked
        // into the database. A mock-based test cannot observe this - it would happily report
        // success even if the partial state change had been persisted.
        Loan reloaded = loanRepository.findById(loan.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(LoanStatus.OPEN);
        assertThat(reloaded.getOverdueAt()).isNull();
    }
}
