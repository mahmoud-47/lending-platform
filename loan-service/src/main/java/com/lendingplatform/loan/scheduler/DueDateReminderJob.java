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
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.PersistJobDataAfterExecution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Runs every morning at 08:00. Reminds customers whose loan is due in 3 days or 1 day.
 * Field-injected - see AbstractSweepJob for why.
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
public class DueDateReminderJob extends AbstractSweepJob {

    private static final Logger log = LoggerFactory.getLogger(DueDateReminderJob.class);
    private static final List<Integer> REMINDER_DAYS_BEFORE_DUE = List.of(3, 1);

    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private ProductServiceClient productServiceClient;
    @Autowired
    private CustomerServiceClient customerServiceClient;
    @Autowired
    private LoanEventPublisher loanEventPublisher;

    @Override
    protected String jobName() {
        return "DUE_DATE_REMINDER";
    }

    @Override
    protected SweepResult doExecute() {
        LocalDate today = LocalDate.now();
        List<Loan> candidates = new ArrayList<>();
        for (int daysBefore : REMINDER_DAYS_BEFORE_DUE) {
            candidates.addAll(loanRepository.findByStatusAndDueDate(LoanStatus.OPEN, today.plusDays(daysBefore)));
        }

        int processed = 0;
        int failed = 0;
        for (Loan loan : candidates) {
            try {
                ProductResponse product = productServiceClient.getProduct(loan.getProductId());
                CustomerResponse customer = customerServiceClient.getCustomer(loan.getCustomerId());
                loanEventPublisher.publish(new LoanEventMessage(
                        LoanEventType.PAYMENT_DUE,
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
                processed++;
            } catch (Exception ex) {
                failed++;
                log.error("Failed to send due-date reminder for loan {}: {}", loan.getId(), ex.getMessage(), ex);
            }
        }
        return new SweepResult(processed, failed);
    }
}
