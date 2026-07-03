package com.lendingplatform.loan.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.client.TenureStructure;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.ChargeMode;
import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentChannel;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.dto.RepaymentRequest;
import com.lendingplatform.loan.exception.BusinessRuleException;
import com.lendingplatform.loan.mapper.LoanMapper;
import com.lendingplatform.loan.mapper.LoanMapperImpl;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.repository.LoanFeeRecordRepository;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.repository.RepaymentRepository;
import com.lendingplatform.loan.statemachine.LoanStateMachine;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class LoanServiceImplTest {

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private RepaymentRepository repaymentRepository;

    @Mock
    private LoanFeeRecordRepository loanFeeRecordRepository;

    @Mock
    private ProductServiceClient productServiceClient;

    @Mock
    private CustomerServiceClient customerServiceClient;

    @Mock
    private LoanEventPublisher loanEventPublisher;

    @Mock
    private TransactionTemplate transactionTemplate;

    private LoanServiceImpl service;

    @BeforeEach
    void setUp() {
        LoanMapper mapper = new LoanMapperImpl();
        LoanRefGenerator refGenerator = new LoanRefGenerator(loanRepository);
        service = new LoanServiceImpl(
                loanRepository,
                repaymentRepository,
                loanFeeRecordRepository,
                productServiceClient,
                customerServiceClient,
                new FeeCalculationService(),
                new LoanScheduleService(),
                new ConsolidatedBillingCalculator(),
                new LoanStateMachine(),
                refGenerator,
                loanEventPublisher,
                mapper,
                transactionTemplate);
        org.mockito.Mockito.lenient().when(loanRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        org.mockito.Mockito.lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<Object> callback = invocation.getArgument(0);
            return callback.doInTransaction(null);
        });
    }

    private ProductResponse fixedLumpSumProduct(UUID productId) {
        return new ProductResponse(
                productId, "QuickLoan30D", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null,
                RepaymentStructure.LUMP_SUM, null, BillingCycleType.INDIVIDUAL, true,
                List.of(new ProductFeeResponse(UUID.randomUUID(), FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null, null, null)));
    }

    private CustomerResponse activeCustomer(UUID customerId, BigDecimal loanLimit) {
        return new CustomerResponse(customerId, "Amara", "Diallo", "amara@example.com", "+221700000000", "ACTIVE", loanLimit, null, "LOW");
    }

    @Test
    void disburse_createsLumpSumLoanWithServiceFeeApplied() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(productServiceClient.getProduct(productId)).thenReturn(fixedLumpSumProduct(productId));
        when(customerServiceClient.getCustomer(customerId)).thenReturn(activeCustomer(customerId, BigDecimal.valueOf(10000)));
        when(loanRepository.findByLoanRef(any())).thenReturn(Optional.empty());
        when(loanRepository.findByCustomerId(customerId)).thenReturn(List.of());

        LoanResponse response = service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(2000), null));

        // principal 2000 + 2.5% service fee (50) = 2050
        assertThat(response.outstandingBalance()).isEqualByComparingTo("2050");
        assertThat(response.status()).isEqualTo(LoanStatus.OPEN);
        assertThat(response.dueDate()).isEqualTo(response.maturityDate());
    }

    @Test
    void disburse_rejectsInactiveProduct() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        ProductResponse inactive = new ProductResponse(
                productId, "Old", BigDecimal.valueOf(500), BigDecimal.valueOf(5000), TenureType.DAYS,
                TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL, false, List.of());
        when(productServiceClient.getProduct(productId)).thenReturn(inactive);

        assertThatThrownBy(() -> service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(1000), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void disburse_rejectsAmountOutsideProductRange() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(productServiceClient.getProduct(productId)).thenReturn(fixedLumpSumProduct(productId));

        assertThatThrownBy(() -> service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(10000), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void disburse_rejectsInactiveCustomer() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(productServiceClient.getProduct(productId)).thenReturn(fixedLumpSumProduct(productId));
        when(customerServiceClient.getCustomer(customerId))
                .thenReturn(new CustomerResponse(customerId, "A", "B", "a@example.com", "+221700000000", "SUSPENDED", BigDecimal.valueOf(10000), null, "LOW"));

        assertThatThrownBy(() -> service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(2000), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void disburse_rejectsWhenExceedingLoanLimit() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        when(productServiceClient.getProduct(productId)).thenReturn(fixedLumpSumProduct(productId));
        when(customerServiceClient.getCustomer(customerId)).thenReturn(activeCustomer(customerId, BigDecimal.valueOf(2000)));
        Loan existingLoan = new Loan(
                "LN-EXIST", customerId, productId, BigDecimal.valueOf(1500), RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, java.time.Instant.now(), java.time.LocalDate.now().plusDays(30));
        when(loanRepository.findByCustomerId(customerId)).thenReturn(List.of(existingLoan));

        assertThatThrownBy(() -> service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(1000), null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("loan limit");
    }

    @Test
    void disburse_requiresTenureValueForFlexibleProduct() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        ProductResponse flexible = new ProductResponse(
                productId, "FlexLoan", BigDecimal.valueOf(500), BigDecimal.valueOf(5000), TenureType.DAYS,
                TenureStructure.FLEXIBLE, null, 7, 90, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL, true, List.of());
        when(productServiceClient.getProduct(productId)).thenReturn(flexible);

        assertThatThrownBy(() -> service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(1000), null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void disburse_generatesInstallmentsForInstallmentProduct() {
        UUID productId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        ProductResponse installmentProduct = new ProductResponse(
                productId, "InstallmentLoan6M", BigDecimal.valueOf(1000), BigDecimal.valueOf(50000), TenureType.MONTHS,
                TenureStructure.FIXED, 6, null, null, RepaymentStructure.INSTALLMENT, 3,
                BillingCycleType.INDIVIDUAL, true, List.of());
        when(productServiceClient.getProduct(productId)).thenReturn(installmentProduct);
        when(customerServiceClient.getCustomer(customerId)).thenReturn(activeCustomer(customerId, BigDecimal.valueOf(50000)));
        when(loanRepository.findByCustomerId(customerId)).thenReturn(List.of());

        LoanResponse response = service.disburse(new DisburseLoanRequest(customerId, productId, BigDecimal.valueOf(9000), null));

        assertThat(response.installments()).hasSize(3);
        assertThat(response.installments().get(2).principalAmount().add(
                response.installments().get(0).principalAmount()).add(response.installments().get(1).principalAmount()))
                .isEqualByComparingTo("9000");
    }

    @Test
    void recordRepayment_closesLumpSumLoanWhenFullyRepaid() {
        Loan loan = new Loan(
                "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000), RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, java.time.Instant.now(), java.time.LocalDate.now().plusDays(30));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(repaymentRepository.existsByReference("REF-1")).thenReturn(false);
        when(productServiceClient.getProduct(loan.getProductId())).thenReturn(fixedLumpSumProduct(loan.getProductId()));
        when(customerServiceClient.getCustomer(loan.getCustomerId())).thenReturn(activeCustomer(loan.getCustomerId(), BigDecimal.valueOf(10000)));

        LoanResponse response = service.recordRepayment(
                loan.getId(), new RepaymentRequest(BigDecimal.valueOf(1000), "REF-1", RepaymentChannel.MOBILE_MONEY));

        assertThat(response.outstandingBalance()).isEqualByComparingTo("0");
        assertThat(response.status()).isEqualTo(LoanStatus.CLOSED);
    }

    @Test
    void recordRepayment_rejectsDuplicateReference() {
        when(repaymentRepository.existsByReference("REF-1")).thenReturn(true);
        UUID loanId = UUID.randomUUID();

        assertThatThrownBy(() -> service.recordRepayment(
                loanId, new RepaymentRequest(BigDecimal.valueOf(100), "REF-1", RepaymentChannel.CASH)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void recordRepayment_concurrentDuplicateReference_throwsBusinessRuleExceptionNotRawError() {
        when(repaymentRepository.existsByReference("REF-1")).thenReturn(false);
        UUID loanId = UUID.randomUUID();
        org.mockito.Mockito.doThrow(new DataIntegrityViolationException("duplicate key value violates unique constraint"))
                .when(transactionTemplate).execute(any());

        assertThatThrownBy(() -> service.recordRepayment(
                loanId, new RepaymentRequest(BigDecimal.valueOf(100), "REF-1", RepaymentChannel.CASH)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("REF-1");
    }

    @Test
    void recordRepayment_rejectsForClosedLoan() {
        Loan loan = new Loan(
                "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000), RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, java.time.Instant.now(), java.time.LocalDate.now().plusDays(30));
        new LoanStateMachine().transition(loan, LoanStatus.CLOSED);
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(repaymentRepository.existsByReference("REF-1")).thenReturn(false);

        assertThatThrownBy(() -> service.recordRepayment(
                loan.getId(), new RepaymentRequest(BigDecimal.valueOf(100), "REF-1", RepaymentChannel.CASH)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void cancel_transitionsToCancelledWhenNoRepayments() {
        Loan loan = new Loan(
                "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000), RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, java.time.Instant.now(), java.time.LocalDate.now().plusDays(30));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(repaymentRepository.existsByLoanId(loan.getId())).thenReturn(false);

        LoanResponse response = service.cancel(loan.getId());

        assertThat(response.status()).isEqualTo(LoanStatus.CANCELLED);
    }

    @Test
    void cancel_rejectsWhenRepaymentsExist() {
        Loan loan = new Loan(
                "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000), RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, java.time.Instant.now(), java.time.LocalDate.now().plusDays(30));
        when(loanRepository.findById(loan.getId())).thenReturn(Optional.of(loan));
        when(repaymentRepository.existsByLoanId(loan.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.cancel(loan.getId())).isInstanceOf(BusinessRuleException.class);
    }
}
