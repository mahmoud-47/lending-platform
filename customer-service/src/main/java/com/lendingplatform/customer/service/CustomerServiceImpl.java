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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerServiceImpl implements CustomerService {

    private static final BigDecimal DEFAULT_LOAN_LIMIT = BigDecimal.valueOf(5000);

    private final CustomerRepository customerRepository;
    private final CreditProfileRepository creditProfileRepository;
    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final CustomerMapper customerMapper;

    public CustomerServiceImpl(
            CustomerRepository customerRepository,
            CreditProfileRepository creditProfileRepository,
            IdempotencyKeyRepository idempotencyKeyRepository,
            CustomerMapper customerMapper) {
        this.customerRepository = customerRepository;
        this.creditProfileRepository = creditProfileRepository;
        this.idempotencyKeyRepository = idempotencyKeyRepository;
        this.customerMapper = customerMapper;
    }

    @Override
    @Transactional
    public CustomerResponse create(CustomerRequest request, String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<IdempotencyKey> existing = idempotencyKeyRepository.findById(idempotencyKey);
            if (existing.isPresent()) {
                return toResponse(findOrThrow(existing.get().getCustomerId()));
            }
        }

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
            idempotencyKeyRepository.save(new IdempotencyKey(idempotencyKey, customer.getId()));
        }

        return customerMapper.toResponse(customer, creditProfile.getRiskBand());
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

    @Override
    @Transactional
    public CustomerResponse updateLoanLimit(UUID id, UpdateLoanLimitRequest request) {
        Customer customer = findOrThrow(id);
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
