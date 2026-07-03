package com.lendingplatform.loan.scheduler;

import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.messaging.LoanEventMessage;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.messaging.LoanEventType;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.statemachine.LoanStateMachine;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.PersistJobDataAfterExecution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs nightly at 02:00. Loans overdue for longer than the configured threshold (90 days by
 * default) are declared uncollectable. Field-injected - see AbstractSweepJob for why.
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
public class WriteOffSweepJob extends AbstractSweepJob {

    private static final Logger log = LoggerFactory.getLogger(WriteOffSweepJob.class);

    @Value("${app.sweep.write-off-after-days}")
    private long writeOffAfterDays;

    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private ProductServiceClient productServiceClient;
    @Autowired
    private CustomerServiceClient customerServiceClient;
    @Autowired
    private LoanStateMachine loanStateMachine;
    @Autowired
    private LoanEventPublisher loanEventPublisher;
    @Autowired
    private TransactionTemplate transactionTemplate;

    @Override
    protected String jobName() {
        return "WRITE_OFF_SWEEP";
    }

    @Override
    protected SweepResult doExecute() {
        Instant cutoff = Instant.now().minusSeconds(writeOffAfterDays * 24 * 3600);
        List<Loan> candidates = loanRepository.findByStatusAndOverdueAtBefore(LoanStatus.OVERDUE, cutoff);

        int processed = 0;
        int failed = 0;
        for (Loan loan : candidates) {
            try {
                transactionTemplate.executeWithoutResult(status -> processLoan(loan.getId()));
                processed++;
            } catch (Exception ex) {
                failed++;
                log.error("Failed to write off loan {}: {}", loan.getId(), ex.getMessage(), ex);
            }
        }
        return new SweepResult(processed, failed);
    }

    private void processLoan(UUID loanId) {
        Loan loan = loanRepository.findById(loanId).orElseThrow();
        if (loan.getStatus() != LoanStatus.OVERDUE) {
            return;
        }
        loanStateMachine.transition(loan, LoanStatus.WRITTEN_OFF);
        loan.setWrittenOffAt(Instant.now());
        loanRepository.save(loan);

        ProductResponse product = productServiceClient.getProduct(loan.getProductId());
        CustomerResponse customer = customerServiceClient.getCustomer(loan.getCustomerId());
        loanEventPublisher.publish(new LoanEventMessage(
                LoanEventType.LOAN_WRITTEN_OFF,
                loan.getId(),
                loan.getLoanRef(),
                loan.getCustomerId(),
                customer.fullName(),
                customer.email(),
                customer.phone(),
                loan.getProductId(),
                product.name(),
                loan.getPrincipalAmount(),
                loan.getOutstandingBalance(),
                null,
                loan.getDueDate(),
                Instant.now(),
                customer.riskBand()));
    }
}
