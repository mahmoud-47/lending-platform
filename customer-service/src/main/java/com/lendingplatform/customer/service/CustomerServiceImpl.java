package com.lendingplatform.customer.service;

import com.lendingplatform.customer.domain.CreditProfile;
import com.lendingplatform.customer.domain.Customer;
import com.lendingplatform.customer.domain.IdempotencyKey;
import com.lendingplatform.customer.domain.RiskBand;
import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import com.lendingplatform.customer.exception.BusinessRuleException;
import com.lendingplatform.customer.exception.ResourceNotFoundException;
import com.lendingplatform.customer.mapper.CustomerMapper;
import com.lendingplatform.customer.repository.CreditProfileRepository;
import com.lendingplatform.customer.repository.CustomerRepository;
import com.lendingplatform.customer.repository.IdempotencyKeyRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class CustomerServiceImpl implements CustomerService {

    private static final Logger log = LoggerFactory.getLogger(CustomerServiceImpl.class);

    private static final BigDecimal DEFAULT_LOAN_LIMIT = BigDecimal.valueOf(5000);

    private final CustomerRepository customerRepository;
    private final CreditProfileRepository creditProfileRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final CustomerMapper customerMapper;
    private final TransactionTemplate transactionTemplate;

    public CustomerServiceImpl(
            CustomerRepository customerRepository,
            CreditProfileRepository creditProfileRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            CustomerMapper customerMapper,
            TransactionTemplate transactionTemplate) {
        this.customerRepository = customerRepository;
        this.creditProfileRepository = creditProfileRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.customerMapper = customerMapper;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * Runs the actual insert in its own explicit transaction, rather than a declarative
     * @Transactional on this method, so a unique-constraint violation - two concurrent requests
     * racing on the same Idempotency-Key, or on the same email/phone/national ID after both
     * passed the existsBy* pre-checks below - can be caught here and resolved instead of leaking
     * as a raw 500. The idempotency_keys row has a foreign key to the customer row, so it must
     * be inserted second; a losing race is only detectable at that final insert, by which point
     * the whole attempt has to roll back together. An explicit transaction boundary makes that
     * rollback-then-recover flow possible, which self-invoking a declaratively-transactional
     * method on this would not (Spring's proxy-based AOP ignores such self-calls).
     */
    @Override
    public CustomerResponse create(CustomerRequest request, String idempotencyKey) {
        boolean hasIdempotencyKey = idempotencyKey != null && !idempotencyKey.isBlank();
        if (hasIdempotencyKey) {
            Optional<UUID> existingCustomerId = findCustomerIdForKey(idempotencyKey);
            if (existingCustomerId.isPresent()) {
                return toResponse(findOrThrow(existingCustomerId.get()));
            }
        }

        try {
            return transactionTemplate.execute(status -> createAndPersist(request, idempotencyKey));
        } catch (DataIntegrityViolationException ex) {
            if (hasIdempotencyKey) {
                return findCustomerIdForKey(idempotencyKey)
                        .map(id -> toResponse(findOrThrow(id)))
                        .orElseThrow(() -> ex);
            }
            throw new BusinessRuleException("a customer with these details already exists");
        }
    }

    private CustomerResponse createAndPersist(CustomerRequest request, String idempotencyKey) {
        if (customerRepository.existsByEmail(request.email())) {
            throw new BusinessRuleException("a customer with email '" + request.email() + "' already exists");
        }
        if (customerRepository.existsByPhone(request.phone())) {
            throw new BusinessRuleException("a customer with phone '" + request.phone() + "' already exists");
        }
        if (customerRepository.existsByNationalId(request.nationalId())) {
            throw new BusinessRuleException("a customer with national ID '" + request.nationalId() + "' already exists");
        }

        BigDecimal loanLimit = request.loanLimit() != null ? request.loanLimit() : DEFAULT_LOAN_LIMIT;
        Customer customer = new Customer(
                request.firstName(),
                request.lastName(),
                request.email(),
                request.phone(),
                request.nationalId(),
                request.dateOfBirth(),
                request.address(),
                loanLimit);
        customerRepository.save(customer);
        CreditProfile creditProfile = new CreditProfile(customer.getId());
        creditProfileRepository.save(creditProfile);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            idempotencyKeyRepository.saveAndFlush(new IdempotencyKey(idempotencyKey, customer.getId()));
        }

        return customerMapper.toResponse(customer, creditProfile.getRiskBand());
    }

    private Optional<UUID> findCustomerIdForKey(String idempotencyKey) {
        return idempotencyKeyRepository.findById(idempotencyKey).map(IdempotencyKey::getCustomerId);
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse getById(UUID id) {
        return toResponse(findOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CustomerResponse> list(Pageable pageable) {
        return customerRepository.findAll(pageable).map(this::toResponse);
    }

    @Override
    @Transactional
    public CustomerResponse updateStatus(UUID id, UpdateStatusRequest request) {
        Customer customer = findOrThrow(id);
        customer.setStatus(request.status());
        return toResponse(customer);
    }

    /**
     * Increasing a loan limit is refused for a HIGH risk-band customer - lowering it is always
     * allowed, since that only reduces exposure. Ties this endpoint to the credit-scoring engine
     * instead of accepting any value from the caller regardless of creditworthiness. Auditing
     * of who made the change and when is handled separately by the JPA auditing listener on
     * Customer (see Auditable/JpaAuditingConfig), which stamps updated_by/updated_at from the
     * X-User-Id header on every save.
     */
    @Override
    @Transactional
    public CustomerResponse updateLoanLimit(UUID id, UpdateLoanLimitRequest request) {
        Customer customer = findOrThrow(id);
        RiskBand riskBand = creditProfileRepository.findByCustomerId(id)
                .map(CreditProfile::getRiskBand)
                .orElse(RiskBand.LOW);

        if (request.loanLimit().compareTo(customer.getLoanLimit()) > 0 && riskBand == RiskBand.HIGH) {
            throw new BusinessRuleException(
                    "cannot increase the loan limit for a HIGH risk-band customer");
        }

        log.info("loan limit for customer {} changed from {} to {} (risk band {})",
                id, customer.getLoanLimit(), request.loanLimit(), riskBand);
        customer.setLoanLimit(request.loanLimit());
        return toResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public CreditProfileResponse getCreditProfile(UUID customerId) {
        findOrThrow(customerId);
        CreditProfile profile = creditProfileRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("credit profile for customer " + customerId + " not found"));
        return customerMapper.toResponse(profile);
    }

    private Customer findOrThrow(UUID id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("customer " + id + " not found"));
    }

    private CustomerResponse toResponse(Customer customer) {
        RiskBand riskBand = creditProfileRepository.findByCustomerId(customer.getId())
                .map(CreditProfile::getRiskBand)
                .orElse(RiskBand.LOW);
        return customerMapper.toResponse(customer, riskBand);
    }
}
