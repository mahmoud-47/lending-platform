package com.lendingplatform.loan.service;

import com.lendingplatform.loan.client.CustomerResponse;
import com.lendingplatform.loan.client.CustomerServiceClient;
import com.lendingplatform.loan.client.ProductFeeResponse;
import com.lendingplatform.loan.client.ProductResponse;
import com.lendingplatform.loan.client.ProductServiceClient;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.Installment;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanFeeRecord;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.dto.RepaymentRequest;
import com.lendingplatform.loan.exception.BusinessRuleException;
import com.lendingplatform.loan.exception.ResourceNotFoundException;
import com.lendingplatform.loan.mapper.LoanMapper;
import com.lendingplatform.loan.messaging.LoanEventMessage;
import com.lendingplatform.loan.messaging.LoanEventPublisher;
import com.lendingplatform.loan.messaging.LoanEventType;
import com.lendingplatform.loan.repository.LoanFeeRecordRepository;
import com.lendingplatform.loan.repository.LoanRepository;
import com.lendingplatform.loan.repository.RepaymentRepository;
import com.lendingplatform.loan.statemachine.LoanStateMachine;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanServiceImpl implements LoanService {

    private final LoanRepository loanRepository;
    private final RepaymentRepository repaymentRepository;
    private final LoanFeeRecordRepository loanFeeRecordRepository;
    private final ProductServiceClient productServiceClient;
    private final CustomerServiceClient customerServiceClient;
    private final FeeCalculationService feeCalculationService;
    private final LoanScheduleService loanScheduleService;
    private final ConsolidatedBillingCalculator consolidatedBillingCalculator;
    private final LoanStateMachine loanStateMachine;
    private final LoanRefGenerator loanRefGenerator;
    private final LoanEventPublisher loanEventPublisher;
    private final LoanMapper loanMapper;

    public LoanServiceImpl(
            LoanRepository loanRepository,
            RepaymentRepository repaymentRepository,
            LoanFeeRecordRepository loanFeeRecordRepository,
            ProductServiceClient productServiceClient,
            CustomerServiceClient customerServiceClient,
            FeeCalculationService feeCalculationService,
            LoanScheduleService loanScheduleService,
            ConsolidatedBillingCalculator consolidatedBillingCalculator,
            LoanStateMachine loanStateMachine,
            LoanRefGenerator loanRefGenerator,
            LoanEventPublisher loanEventPublisher,
            LoanMapper loanMapper) {
        this.loanRepository = loanRepository;
        this.repaymentRepository = repaymentRepository;
        this.loanFeeRecordRepository = loanFeeRecordRepository;
        this.productServiceClient = productServiceClient;
        this.customerServiceClient = customerServiceClient;
        this.feeCalculationService = feeCalculationService;
        this.loanScheduleService = loanScheduleService;
        this.consolidatedBillingCalculator = consolidatedBillingCalculator;
        this.loanStateMachine = loanStateMachine;
        this.loanRefGenerator = loanRefGenerator;
        this.loanEventPublisher = loanEventPublisher;
        this.loanMapper = loanMapper;
    }

    @Override
    @Transactional
    public LoanResponse disburse(DisburseLoanRequest request) {
        ProductResponse product = productServiceClient.getProduct(request.productId());
        if (!product.active()) {
            throw new BusinessRuleException("product " + request.productId() + " is not active");
        }
        if (request.principalAmount().compareTo(product.minAmount()) < 0
                || request.principalAmount().compareTo(product.maxAmount()) > 0) {
            throw new BusinessRuleException("principal amount must be between " + product.minAmount() + " and " + product.maxAmount());
        }

        int tenureValue = resolveTenureValue(product, request.tenureValue());
        if (product.repaymentStructure() == RepaymentStructure.INSTALLMENT && tenureValue < product.installmentCount()) {
            throw new BusinessRuleException("tenureValue must be greater than or equal to installmentCount");
        }

        CustomerResponse customer = customerServiceClient.getCustomer(request.customerId());
        if (!customer.isActive()) {
            throw new BusinessRuleException("customer " + request.customerId() + " is not active");
        }

        BigDecimal currentOutstanding = sumOutstandingBalanceForActiveLoans(request.customerId());
        if (currentOutstanding.add(request.principalAmount()).compareTo(customer.loanLimit()) > 0) {
            throw new BusinessRuleException("this loan would exceed the customer's loan limit");
        }

        Instant disbursedAt = Instant.now();
        LocalDate today = LocalDate.now();
        TenureType tenureType = product.tenureType();

        Optional<ProductFeeResponse> serviceFeeConfig = findFee(product, FeeType.SERVICE_FEE);
        BigDecimal serviceFee = serviceFeeConfig
                .map(fee -> feeCalculationService.calculateServiceFee(fee, request.principalAmount()))
                .orElse(BigDecimal.ZERO);

        LocalDate naturalMaturityDate = loanScheduleService.computeMaturityDate(today, tenureType, tenureValue);

        Loan loan = new Loan(
                loanRefGenerator.generate(),
                request.customerId(),
                request.productId(),
                request.principalAmount(),
                product.repaymentStructure(),
                product.billingCycleType(),
                tenureType,
                tenureValue,
                disbursedAt,
                naturalMaturityDate);

        if (product.repaymentStructure() == RepaymentStructure.INSTALLMENT) {
            List<Installment> installments = loanScheduleService.generateInstallments(
                    request.principalAmount(), serviceFee, today, tenureType, tenureValue, product.installmentCount());
            if (product.billingCycleType() == BillingCycleType.CONSOLIDATED) {
                installments.forEach(installment -> installment.setDueDate(
                        consolidatedBillingCalculator.snapToConsolidatedDay(installment.getDueDate(), requireConsolidatedDay(customer))));
            }
            installments.forEach(loan::addInstallment);
            loan.setDueDate(installments.get(installments.size() - 1).getDueDate());
            loan.setMaturityDate(loan.getDueDate());
        } else if (product.billingCycleType() == BillingCycleType.CONSOLIDATED) {
            LocalDate snapped = consolidatedBillingCalculator.snapToConsolidatedDay(naturalMaturityDate, requireConsolidatedDay(customer));
            loan.setMaturityDate(snapped);
            loan.setDueDate(snapped);
        }

        if (serviceFee.compareTo(BigDecimal.ZERO) > 0) {
            loan.chargeFee(serviceFee);
        }

        loanRepository.save(loan);

        if (serviceFee.compareTo(BigDecimal.ZERO) > 0) {
            loanFeeRecordRepository.save(
                    new LoanFeeRecord(loan.getId(), null, FeeType.SERVICE_FEE, "Service fee at disbursement", serviceFee, today));
        }

        loanEventPublisher.publish(toEvent(loan, LoanEventType.LOAN_CREATED, customer, product, null));

        return loanMapper.toResponse(loan);
    }

    @Override
    @Transactional(readOnly = true)
    public LoanResponse getById(UUID id) {
        return loanMapper.toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LoanResponse> listByCustomer(UUID customerId) {
        return loanRepository.findByCustomerId(customerId).stream().map(loanMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public LoanResponse recordRepayment(UUID loanId, RepaymentRequest request) {
        if (repaymentRepository.existsByReference(request.reference())) {
            throw new BusinessRuleException("a repayment with reference '" + request.reference() + "' was already recorded");
        }

        Loan loan = findOrThrow(loanId);
        if (loan.getStatus() != LoanStatus.OPEN && loan.getStatus() != LoanStatus.OVERDUE) {
            throw new BusinessRuleException("cannot record a repayment against a loan in status " + loan.getStatus());
        }

        UUID primaryInstallmentId = loan.isInstallmentBased() ? applyWaterfall(loan, request.amount()) : null;
        loan.applyRepayment(request.amount());

        com.lendingplatform.loan.domain.Repayment repayment = new com.lendingplatform.loan.domain.Repayment(
                loan.getId(), primaryInstallmentId, request.amount(), request.reference(), request.channel());
        repaymentRepository.save(repayment);

        boolean closed = loan.isFullyRepaid();
        if (closed) {
            loanStateMachine.transition(loan, LoanStatus.CLOSED);
        }

        CustomerResponse customer = customerServiceClient.getCustomer(loan.getCustomerId());
        ProductResponse product = productServiceClient.getProduct(loan.getProductId());
        loanEventPublisher.publish(toEvent(loan, LoanEventType.REPAYMENT_RECEIVED, customer, product, request.amount()));

        return loanMapper.toResponse(loan);
    }

    @Override
    @Transactional
    public LoanResponse cancel(UUID loanId) {
        Loan loan = findOrThrow(loanId);
        if (repaymentRepository.existsByLoanId(loanId)) {
            throw new BusinessRuleException("cannot cancel a loan that already has repayments recorded");
        }
        loanStateMachine.transition(loan, LoanStatus.CANCELLED);
        loan.setCancelledAt(Instant.now());
        return loanMapper.toResponse(loan);
    }

    /**
     * Applies the payment to the earliest unsettled installment first, spilling any excess to
     * the next one in sequence. Returns the id of the first installment touched, used as the
     * repayment record's "primary" installment reference.
     */
    private UUID applyWaterfall(Loan loan, BigDecimal amount) {
        BigDecimal remaining = amount;
        UUID firstTouched = null;
        for (Installment installment : loan.getInstallments()) {
            if (installment.isSettled() || remaining.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal applied = installment.applyPayment(remaining);
            remaining = remaining.subtract(applied);
            if (firstTouched == null && applied.compareTo(BigDecimal.ZERO) > 0) {
                firstTouched = installment.getId();
            }
        }
        return firstTouched;
    }

    private int resolveTenureValue(ProductResponse product, Integer requestedTenureValue) {
        if (product.tenureStructure() == com.lendingplatform.loan.client.TenureStructure.FIXED) {
            return product.tenureValue();
        }
        if (requestedTenureValue == null) {
            throw new BusinessRuleException("tenureValue is required for a FLEXIBLE tenure product");
        }
        if (requestedTenureValue < product.minTenure() || requestedTenureValue > product.maxTenure()) {
            throw new BusinessRuleException(
                    "tenureValue must be between " + product.minTenure() + " and " + product.maxTenure());
        }
        return requestedTenureValue;
    }

    private BigDecimal sumOutstandingBalanceForActiveLoans(UUID customerId) {
        return loanRepository.findByCustomerId(customerId).stream()
                .filter(loan -> loan.getStatus() == LoanStatus.OPEN || loan.getStatus() == LoanStatus.OVERDUE)
                .map(Loan::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Optional<ProductFeeResponse> findFee(ProductResponse product, FeeType feeType) {
        return product.fees().stream().filter(fee -> fee.feeType() == feeType).findFirst();
    }

    private int requireConsolidatedDay(CustomerResponse customer) {
        if (customer.consolidatedBillingDay() == null) {
            throw new BusinessRuleException("customer has no consolidatedBillingDay configured for a CONSOLIDATED billing product");
        }
        return customer.consolidatedBillingDay();
    }

    private Loan findOrThrow(UUID id) {
        return loanRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("loan " + id + " not found"));
    }

    private LoanEventMessage toEvent(
            Loan loan, LoanEventType eventType, CustomerResponse customer, ProductResponse product, BigDecimal repaymentAmount) {
        return new LoanEventMessage(
                eventType,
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
                repaymentAmount,
                loan.getDueDate(),
                Instant.now(),
                customer.riskBand());
    }
}
