package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.client.TenureStructure;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.ChargeMode;
import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanFeeRecord;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.ServiceFeeTiming;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.repository.LoanFeeRecordRepository;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.service.FeeCalculationService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class PostDisbursementFeeSweepJobTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private LoanFeeRecordRepository loanFeeRecordRepository;

    @Mock
    private ProductServiceClient productServiceClient;

    @Mock
    private TransactionTemplate transactionTemplate;

    private PostDisbursementFeeSweepJob job;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        job = new PostDisbursementFeeSweepJob();
        ReflectionTestUtils.setField(job, "loanRepository", loanRepository);
        ReflectionTestUtils.setField(job, "loanFeeRecordRepository", loanFeeRecordRepository);
        ReflectionTestUtils.setField(job, "productServiceClient", productServiceClient);
        ReflectionTestUtils.setField(job, "feeCalculationService", new FeeCalculationService());
        ReflectionTestUtils.setField(job, "transactionTemplate", transactionTemplate);

        lenient().doAnswer(inv -> {
            Consumer<TransactionStatus> consumer = inv.getArgument(0);
            consumer.accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        lenient().when(loanRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Loan openLoanDisbursedDaysAgo(long daysAgo) {
        return new Loan(
                "LN-" + UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                RepaymentStructure.LUMP_SUM, BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30,
                Instant.now().minus(daysAgo, ChronoUnit.DAYS), LocalDate.now().plusDays(30));
    }

    private ProductResponse productWithFees(List<ProductFeeResponse> fees) {
        return new ProductResponse(
                UUID.randomUUID(), "TestProduct", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null,
                RepaymentStructure.LUMP_SUM, null, BillingCycleType.INDIVIDUAL, true, fees);
    }

    private ProductFeeResponse postDisbursementServiceFee(int daysAfterDisbursement) {
        return new ProductFeeResponse(
                UUID.randomUUID(), FeeType.SERVICE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(50), null, null,
                ServiceFeeTiming.POST_DISBURSEMENT, daysAfterDisbursement, null, null);
    }

    @Test
    void doExecute_chargesFeeWhenTriggerDateHasPassedAndUnpaid() {
        Loan loan = openLoanDisbursedDaysAgo(10);
        BigDecimal initialBalance = loan.getOutstandingBalance();
        when(loanRepository.findByStatus(com.lendingplatform.loan.domain.LoanStatus.OPEN)).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(productServiceClient.getProduct(loan.getProductId())).thenReturn(productWithFees(List.of(postDisbursementServiceFee(7))));
        when(loanFeeRecordRepository.existsByLoanIdAndFeeType(loan.getId(), FeeType.SERVICE_FEE)).thenReturn(false);

        SweepResult result = job.doExecute();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(result.failed()).isEqualTo(0);
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(initialBalance.add(BigDecimal.valueOf(50)));
        org.mockito.Mockito.verify(loanFeeRecordRepository).save(any(LoanFeeRecord.class));
        org.mockito.Mockito.verify(loanRepository).save(loan);
    }

    @Test
    void doExecute_doesNotChargeWhenTriggerDateHasNotPassedYet() {
        Loan loan = openLoanDisbursedDaysAgo(3);
        BigDecimal initialBalance = loan.getOutstandingBalance();
        when(loanRepository.findByStatus(com.lendingplatform.loan.domain.LoanStatus.OPEN)).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(productServiceClient.getProduct(loan.getProductId())).thenReturn(productWithFees(List.of(postDisbursementServiceFee(7))));

        SweepResult result = job.doExecute();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(initialBalance);
        org.mockito.Mockito.verify(loanFeeRecordRepository, never()).save(any());
        org.mockito.Mockito.verify(loanRepository, never()).save(any());
    }

    @Test
    void doExecute_doesNotChargeWhenAlreadyCharged() {
        Loan loan = openLoanDisbursedDaysAgo(10);
        BigDecimal initialBalance = loan.getOutstandingBalance();
        when(loanRepository.findByStatus(com.lendingplatform.loan.domain.LoanStatus.OPEN)).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(productServiceClient.getProduct(loan.getProductId())).thenReturn(productWithFees(List.of(postDisbursementServiceFee(7))));
        when(loanFeeRecordRepository.existsByLoanIdAndFeeType(loan.getId(), FeeType.SERVICE_FEE)).thenReturn(true);

        SweepResult result = job.doExecute();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(initialBalance);
        org.mockito.Mockito.verify(loanFeeRecordRepository, never()).save(any());
        org.mockito.Mockito.verify(loanRepository, never()).save(any());
    }

    @Test
    void doExecute_doesNotChargeForProductWithServiceFeeTimingNullOrAtDisbursement() {
        Loan loan = openLoanDisbursedDaysAgo(10);
        BigDecimal initialBalance = loan.getOutstandingBalance();
        ProductFeeResponse atDisbursementFee = new ProductFeeResponse(
                UUID.randomUUID(), FeeType.SERVICE_FEE, ChargeMode.FLAT, BigDecimal.valueOf(50), null, null,
                null, null, null, null);
        when(loanRepository.findByStatus(com.lendingplatform.loan.domain.LoanStatus.OPEN)).thenReturn(List.of(loan));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(productServiceClient.getProduct(loan.getProductId())).thenReturn(productWithFees(List.of(atDisbursementFee)));

        SweepResult result = job.doExecute();

        assertThat(result.processed()).isEqualTo(1);
        assertThat(loan.getOutstandingBalance()).isEqualByComparingTo(initialBalance);
        org.mockito.Mockito.verify(loanFeeRecordRepository, never()).save(any());
        org.mockito.Mockito.verify(loanRepository, never()).save(any());
    }
}
