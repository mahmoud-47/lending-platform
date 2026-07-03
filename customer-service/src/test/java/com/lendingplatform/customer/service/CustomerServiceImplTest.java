package com.lendingplatform.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.lendingplatform.customer.domain.CreditProfile;
import com.lendingplatform.customer.domain.Customer;
import com.lendingplatform.customer.domain.CustomerStatus;
import com.lendingplatform.customer.domain.IdempotencyKey;
import com.lendingplatform.customer.domain.RiskBand;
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
import java.time.LocalDate;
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
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CreditProfileRepository creditProfileRepository;

    @Mock
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Mock
    private CustomerMapper customerMapper;

    @Mock
    private TransactionTemplate transactionTemplate;

    private CustomerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CustomerServiceImpl(
                customerRepository, creditProfileRepository, idempotencyKeyRepository, customerMapper, transactionTemplate);

        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<CustomerResponse> callback = invocation.getArgument(0);
            return callback.doInTransaction(null);
        });
    }

    private CustomerRequest validRequest(BigDecimal loanLimit) {
        return new CustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", loanLimit);
    }

    private CustomerResponse sampleResponse(UUID id, BigDecimal loanLimit) {
        return new CustomerResponse(id, "Amara", "Diallo", "amara@example.com",
                "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                CustomerStatus.ACTIVE, loanLimit, null, RiskBand.LOW);
    }

    @Test
    void create_persistsCustomerAndDefaultCreditProfile() {
        when(customerRepository.existsByEmail(any())).thenReturn(false);
        when(customerRepository.existsByPhone(any())).thenReturn(false);
        when(customerRepository.existsByNationalId(any())).thenReturn(false);
        when(customerMapper.toResponse(any(Customer.class), any(RiskBand.class)))
                .thenReturn(sampleResponse(UUID.randomUUID(), BigDecimal.valueOf(10000)));

        CustomerResponse response = service.create(validRequest(BigDecimal.valueOf(10000)), null);

        assertThat(response.loanLimit()).isEqualByComparingTo("10000");
        org.mockito.Mockito.verify(customerRepository).save(any(Customer.class));
        org.mockito.Mockito.verify(creditProfileRepository).save(any());
        org.mockito.Mockito.verifyNoInteractions(idempotencyKeyRepository);
    }

    @Test
    void create_appliesDefaultLoanLimitWhenNotProvided() {
        when(customerRepository.existsByEmail(any())).thenReturn(false);
        when(customerRepository.existsByPhone(any())).thenReturn(false);
        when(customerRepository.existsByNationalId(any())).thenReturn(false);
        org.mockito.ArgumentCaptor<Customer> captor = org.mockito.ArgumentCaptor.forClass(Customer.class);
        when(customerMapper.toResponse(any(Customer.class), any(RiskBand.class)))
                .thenReturn(sampleResponse(UUID.randomUUID(), BigDecimal.valueOf(5000)));

        service.create(validRequest(null), null);

        org.mockito.Mockito.verify(customerRepository).save(captor.capture());
        assertThat(captor.getValue().getLoanLimit()).isEqualByComparingTo("5000");
    }

    @Test
    void create_rejectsDuplicateEmail() {
        when(customerRepository.existsByEmail("amara@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest(BigDecimal.TEN), null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void create_withNewIdempotencyKey_createsCustomerAndPersistsKey() {
        when(idempotencyKeyRepository.findById("key-1")).thenReturn(Optional.empty());
        when(customerRepository.existsByEmail(any())).thenReturn(false);
        when(customerRepository.existsByPhone(any())).thenReturn(false);
        when(customerRepository.existsByNationalId(any())).thenReturn(false);
        when(customerMapper.toResponse(any(Customer.class), any(RiskBand.class)))
                .thenReturn(sampleResponse(UUID.randomUUID(), BigDecimal.valueOf(10000)));

        service.create(validRequest(BigDecimal.valueOf(10000)), "key-1");

        org.mockito.ArgumentCaptor<IdempotencyKey> captor = org.mockito.ArgumentCaptor.forClass(IdempotencyKey.class);
        org.mockito.Mockito.verify(idempotencyKeyRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getKey()).isEqualTo("key-1");
        org.mockito.Mockito.verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void create_withPreviouslySeenIdempotencyKey_returnsOriginalCustomerWithoutRecreating() {
        Customer originalCustomer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
        UUID originalCustomerId = originalCustomer.getId();
        when(idempotencyKeyRepository.findById("key-1"))
                .thenReturn(Optional.of(new IdempotencyKey("key-1", originalCustomerId)));
        when(customerRepository.findById(originalCustomerId)).thenReturn(Optional.of(originalCustomer));
        when(creditProfileRepository.findByCustomerId(originalCustomerId)).thenReturn(Optional.empty());
        when(customerMapper.toResponse(originalCustomer, RiskBand.LOW))
                .thenReturn(sampleResponse(originalCustomerId, BigDecimal.valueOf(10000)));

        CustomerResponse response = service.create(validRequest(BigDecimal.valueOf(10000)), "key-1");

        assertThat(response.id()).isEqualTo(originalCustomerId);
        // The retry must be a pure read: no new customer, no uniqueness checks, no second key row.
        org.mockito.Mockito.verify(customerRepository, org.mockito.Mockito.never()).save(any());
        org.mockito.Mockito.verify(customerRepository, org.mockito.Mockito.never()).existsByEmail(any());
        org.mockito.Mockito.verify(idempotencyKeyRepository, org.mockito.Mockito.never()).saveAndFlush(any());
    }

    @Test
    void list_returnsPagedCustomers() {
        Customer customer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(5000));
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 20);
        when(customerRepository.findAll(pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(java.util.List.of(customer)));
        when(creditProfileRepository.findByCustomerId(customer.getId())).thenReturn(Optional.empty());
        when(customerMapper.toResponse(customer, RiskBand.LOW)).thenReturn(sampleResponse(customer.getId(), BigDecimal.valueOf(5000)));

        org.springframework.data.domain.Page<CustomerResponse> result = service.list(pageable);

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void getById_throwsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(customerRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStatus_changesStatus() {
        Customer customer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(5000));
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(creditProfileRepository.findByCustomerId(customer.getId())).thenReturn(Optional.empty());
        when(customerMapper.toResponse(customer, RiskBand.LOW)).thenReturn(
                new CustomerResponse(customer.getId(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.SUSPENDED, BigDecimal.valueOf(5000), null, RiskBand.LOW));

        CustomerResponse response = service.updateStatus(customer.getId(), new UpdateStatusRequest(CustomerStatus.SUSPENDED));

        assertThat(response.status()).isEqualTo(CustomerStatus.SUSPENDED);
        assertThat(customer.getStatus()).isEqualTo(CustomerStatus.SUSPENDED);
    }

    @Test
    void updateLoanLimit_changesLimit() {
        Customer customer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(5000));
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(creditProfileRepository.findByCustomerId(customer.getId())).thenReturn(Optional.empty());
        when(customerMapper.toResponse(customer, RiskBand.LOW)).thenReturn(
                new CustomerResponse(customer.getId(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.ACTIVE, BigDecimal.valueOf(20000), null, RiskBand.LOW));

        service.updateLoanLimit(customer.getId(), new UpdateLoanLimitRequest(BigDecimal.valueOf(20000)));

        assertThat(customer.getLoanLimit()).isEqualByComparingTo("20000");
    }

    @Test
    void updateLoanLimit_increaseForHighRiskCustomer_throwsBusinessRuleException() {
        Customer customer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(5000));
        CreditProfile highRiskProfile = new CreditProfile(customer.getId());
        highRiskProfile.setRiskBand(RiskBand.HIGH);
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(creditProfileRepository.findByCustomerId(customer.getId())).thenReturn(Optional.of(highRiskProfile));

        assertThatThrownBy(() ->
                service.updateLoanLimit(customer.getId(), new UpdateLoanLimitRequest(BigDecimal.valueOf(10000))))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(customer.getLoanLimit()).isEqualByComparingTo("5000");
    }

    @Test
    void updateLoanLimit_decreaseForHighRiskCustomer_isAllowed() {
        Customer customer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(5000));
        CreditProfile highRiskProfile = new CreditProfile(customer.getId());
        highRiskProfile.setRiskBand(RiskBand.HIGH);
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(creditProfileRepository.findByCustomerId(customer.getId())).thenReturn(Optional.of(highRiskProfile));
        when(customerMapper.toResponse(customer, RiskBand.HIGH)).thenReturn(
                new CustomerResponse(customer.getId(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.ACTIVE, BigDecimal.valueOf(2000), null, RiskBand.HIGH));

        service.updateLoanLimit(customer.getId(), new UpdateLoanLimitRequest(BigDecimal.valueOf(2000)));

        assertThat(customer.getLoanLimit()).isEqualByComparingTo("2000");
    }

    @Test
    void create_concurrentRequestsWithSameIdempotencyKey_returnsWinningCustomerInsteadOfRawError() {
        Customer winningCustomer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
        UUID winningCustomerId = winningCustomer.getId();
        when(idempotencyKeyRepository.findById("key-1"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(new IdempotencyKey("key-1", winningCustomerId)));
        org.mockito.Mockito.doThrow(new DataIntegrityViolationException("duplicate key"))
                .when(transactionTemplate).execute(any());
        when(customerRepository.findById(winningCustomerId)).thenReturn(Optional.of(winningCustomer));
        when(creditProfileRepository.findByCustomerId(winningCustomerId)).thenReturn(Optional.empty());
        when(customerMapper.toResponse(winningCustomer, RiskBand.LOW))
                .thenReturn(sampleResponse(winningCustomerId, BigDecimal.valueOf(10000)));

        CustomerResponse response = service.create(validRequest(BigDecimal.valueOf(10000)), "key-1");

        assertThat(response.id()).isEqualTo(winningCustomerId);
    }

    @Test
    void create_concurrentDuplicateWithoutIdempotencyKey_throwsBusinessRuleException() {
        org.mockito.Mockito.doThrow(new DataIntegrityViolationException("duplicate key"))
                .when(transactionTemplate).execute(any());

        assertThatThrownBy(() -> service.create(validRequest(BigDecimal.valueOf(10000)), null))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void toResponse_usesActualRiskBandFromCreditProfileWhenPresent() {
        Customer customer = new Customer(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(5000));
        CreditProfile highRiskProfile = new CreditProfile(customer.getId());
        highRiskProfile.setRiskBand(RiskBand.HIGH);
        when(customerRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
        when(creditProfileRepository.findByCustomerId(customer.getId())).thenReturn(Optional.of(highRiskProfile));
        when(customerMapper.toResponse(customer, RiskBand.HIGH)).thenReturn(
                new CustomerResponse(customer.getId(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.ACTIVE, BigDecimal.valueOf(5000), null, RiskBand.HIGH));

        CustomerResponse response = service.getById(customer.getId());

        assertThat(response.riskBand()).isEqualTo(RiskBand.HIGH);
    }
}
