package com.lendingplatform.loan.scheduler;

import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanFeeRecord;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.ServiceFeeTiming;
import com.lendingplatform.loan.repository.LoanFeeRecordRepository;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.service.FeeCalculationService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.PersistJobDataAfterExecution;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs nightly at 03:00. Charges the SERVICE_FEE for loans whose product configures
 * serviceFeeTiming = POST_DISBURSEMENT, once daysAfterDisbursement has elapsed since the loan's
 * disbursedAt timestamp. Candidates are every OPEN loan (regardless of due date), since a loan can
 * be waiting on a post-disbursement fee well before it becomes overdue. Field-injected - see
 * AbstractSweepJob for why.
 */
@DisallowConcurrentExecution
@PersistJobDataAfterExecution
public class PostDisbursementFeeSweepJob extends AbstractSweepJob {

    private static final Logger log = LoggerFactory.getLogger(PostDisbursementFeeSweepJob.class);

    @Autowired
    private LoanRepository loanRepository;
    @Autowired
    private LoanFeeRecordRepository loanFeeRecordRepository;
    @Autowired
    private ProductServiceClient productServiceClient;
    @Autowired
    private FeeCalculationService feeCalculationService;
    @Autowired
    private TransactionTemplate transactionTemplate;

    @Override
    protected String jobName() {
        return "POST_DISBURSEMENT_FEE_SWEEP";
    }

    @Override
    protected SweepResult doExecute() {
        LocalDate today = LocalDate.now();
        List<Loan> candidates = loanRepository.findByStatus(LoanStatus.OPEN);

        int processed = 0;
        int failed = 0;
        for (Loan loan : candidates) {
            try {
                transactionTemplate.executeWithoutResult(status -> processLoan(loan.getId(), today));
                processed++;
            } catch (Exception ex) {
                failed++;
                log.error("Failed to process loan {} in post-disbursement fee sweep: {}", loan.getId(), ex.getMessage(), ex);
            }
        }
        return new SweepResult(processed, failed);
    }

    private void processLoan(UUID loanId, LocalDate today) {
        Loan loan = loanRepository.findById(loanId).orElseThrow();
        if (loan.getDisbursedAt() == null) {
            return;
        }

        ProductResponse product = productServiceClient.getProduct(loan.getProductId());
        Optional<ProductFeeResponse> serviceFeeConfig = findFee(product, FeeType.SERVICE_FEE);
        if (serviceFeeConfig.isEmpty()) {
            return;
        }

        ProductFeeResponse fee = serviceFeeConfig.get();
        if (fee.serviceFeeTiming() != ServiceFeeTiming.POST_DISBURSEMENT || fee.daysAfterDisbursement() == null) {
            return;
        }

        LocalDate disbursedDate = loan.getDisbursedAt().atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate triggerDate = disbursedDate.plusDays(fee.daysAfterDisbursement());
        if (today.isBefore(triggerDate)) {
            return;
        }

        if (loanFeeRecordRepository.existsByLoanIdAndFeeType(loan.getId(), FeeType.SERVICE_FEE)) {
            return;
        }

        BigDecimal amount = feeCalculationService.calculateServiceFee(fee, loan.getPrincipalAmount());
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            loan.chargeFee(amount);
            loanFeeRecordRepository.save(
                    new LoanFeeRecord(loan.getId(), null, FeeType.SERVICE_FEE, "Post-disbursement service fee", amount, today));
            loanRepository.save(loan);
        }
    }

    private Optional<ProductFeeResponse> findFee(ProductResponse product, FeeType feeType) {
        return product.fees().stream().filter(f -> f.feeType() == feeType).findFirst();
    }
}
