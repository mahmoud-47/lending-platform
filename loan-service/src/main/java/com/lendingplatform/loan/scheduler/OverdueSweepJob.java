package com.lendingplatform.loan.scheduler;

import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanFeeRecord;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.messaging.LoanEventMessage;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.messaging.LoanEventType;
import com.lendingplatform.loan.repository.LoanFeeRecordRepository;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.service.FeeCalculationService;
import com.lendingplatform.loan.statemachine.LoanStateMachine;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.PersistJobDataAfterExecution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs nightly at 01:00. Transitions newly-overdue OPEN loans to OVERDUE, and charges daily/
 * late fees on both newly- and already-overdue loans. Field-injected - see AbstractSweepJob
 * for why.
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
public class OverdueSweepJob extends AbstractSweepJob {

    private static final Logger log = LoggerFactory.getLogger(OverdueSweepJob.class);

    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private LoanFeeRecordRepository loanFeeRecordRepository;
    @Autowired
    private ProductServiceClient productServiceClient;
    @Autowired
    private CustomerServiceClient customerServiceClient;
    @Autowired
    private FeeCalculationService feeCalculationService;
    @Autowired
    private LoanStateMachine loanStateMachine;
    @Autowired
    private LoanEventPublisher loanEventPublisher;
    @Autowired
    private TransactionTemplate transactionTemplate;

    @Override
    protected String jobName() {
        return "OVERDUE_SWEEP";
    }

    @Override
    protected SweepResult doExecute() {
        LocalDate today = LocalDate.now();
        List<Loan> candidates = new ArrayList<>();
        candidates.addAll(loanRepository.findByStatusAndDueDateBefore(LoanStatus.OPEN, today));
        candidates.addAll(loanRepository.findByStatus(LoanStatus.OVERDUE));

        int processed = 0;
        int failed = 0;
        for (Loan loan : candidates) {
            try {
                transactionTemplate.executeWithoutResult(status -> processLoan(loan.getId(), today));
                processed++;
            } catch (Exception ex) {
                failed++;
                log.error("Failed to process loan {} in overdue sweep: {}", loan.getId(), ex.getMessage(), ex);
            }
        }
        return new SweepResult(processed, failed);
    }

    private void processLoan(java.util.UUID loanId, LocalDate today) {
        Loan loan = loanRepository.findById(loanId).orElseThrow();
        boolean justBecameOverdue = loan.getStatus() == LoanStatus.OPEN;

        if (justBecameOverdue) {
            loanStateMachine.transition(loan, LoanStatus.OVERDUE);
            loan.setOverdueAt(Instant.now());
        }

        ProductResponse product = productServiceClient.getProduct(loan.getProductId());

        chargeDailyFee(loan, product, today);
        chargeLateFeeIfGraceElapsed(loan, product, today);

        loanRepository.save(loan);

        if (justBecameOverdue) {
            CustomerResponse customer = customerServiceClient.getCustomer(loan.getCustomerId());
            loanEventPublisher.publish(toEvent(loan, customer, product));
        }
    }

    private void chargeDailyFee(Loan loan, ProductResponse product, LocalDate today) {
        findFee(product, FeeType.DAILY_FEE).ifPresent(fee -> {
            if (loanFeeRecordRepository.existsByLoanIdAndFeeTypeAndChargedFor(loan.getId(), FeeType.DAILY_FEE, today)) {
                return;
            }
            if (fee.maxAccrualAmount() != null) {
                BigDecimal alreadyCharged = loanFeeRecordRepository.sumAmountByLoanIdAndFeeType(loan.getId(), FeeType.DAILY_FEE);
                if (alreadyCharged.compareTo(fee.maxAccrualAmount()) >= 0) {
                    return;
                }
            }
            long daysOverdue = java.time.temporal.ChronoUnit.DAYS.between(loan.getDueDate(), today);
            BigDecimal amount = feeCalculationService.calculateDailyFee(
                    fee, loan.getPrincipalAmount(), today.minusDays(1), today, daysOverdue);
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                loan.chargeFee(amount);
                loanFeeRecordRepository.save(
                        new LoanFeeRecord(loan.getId(), null, FeeType.DAILY_FEE, "Daily fee for " + today, amount, today));
            }
        });
    }

    private void chargeLateFeeIfGraceElapsed(Loan loan, ProductResponse product, LocalDate today) {
        findFee(product, FeeType.LATE_FEE).ifPresent(fee -> {
            if (loanFeeRecordRepository.existsByLoanIdAndFeeTypeAndChargedFor(loan.getId(), FeeType.LATE_FEE, loan.getDueDate())) {
                return;
            }
            BigDecimal amount = feeCalculationService.calculateLateFee(fee, loan.getOutstandingBalance(), loan.getDueDate(), today);
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                loan.chargeFee(amount);
                loanFeeRecordRepository.save(new LoanFeeRecord(
                        loan.getId(), null, FeeType.LATE_FEE, "Late fee for due date " + loan.getDueDate(), amount, loan.getDueDate()));
            }
        });
    }

    private Optional<ProductFeeResponse> findFee(ProductResponse product, FeeType feeType) {
        return product.fees().stream().filter(fee -> fee.feeType() == feeType).findFirst();
    }

    private LoanEventMessage toEvent(Loan loan, CustomerResponse customer, ProductResponse product) {
        return new LoanEventMessage(
                LoanEventType.LOAN_OVERDUE,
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
                customer.riskBand());
    }
}
