package com.lendingplatform.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lendingplatform.customer.domain.Customer;
import com.lendingplatform.customer.domain.CustomerStatus;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import com.lendingplatform.customer.exception.BusinessRuleException;
import com.lendingplatform.customer.exception.ResourceNotFoundException;
import com.lendingplatform.customer.mapper.CustomerMapper;
import com.lendingplatform.customer.repository.CreditProfileRepository;
import com.lendingplatform.customer.repository.CustomerRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerServiceImplTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CreditProfileRepository creditProfileRepository;

    @Mock
    private CustomerMapper customerMapper;

    private CustomerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new CustomerServiceImpl(customerRepository, creditProfileRepository, customerMapper);
    }

    private CustomerRequest validRequest(BigDecimal loanLimit) {
        return new CustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", loanLimit);
    }

    @Test
    void create_persistsCustomerAndDefaultCreditProfile() {
        when(customerRepository.existsByEmail(any())).thenReturn(false);
        when(customerRepository.existsByPhone(any())).thenReturn(false);
        when(customerRepository.existsByNationalId(any())).thenReturn(false);
        when(customerMapper.toResponse(any(Customer.class))).thenReturn(
                new CustomerResponse(UUID.randomUUID(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.ACTIVE, BigDecimal.valueOf(10000), null));

        CustomerResponse response = service.create(validRequest(BigDecimal.valueOf(10000)));

        assertThat(response.loanLimit()).isEqualByComparingTo("10000");
        org.mockito.Mockito.verify(customerRepository).save(any(Customer.class));
        org.mockito.Mockito.verify(creditProfileRepository).save(any());
    }

    @Test
    void create_appliesDefaultLoanLimitWhenNotProvided() {
        when(customerRepository.existsByEmail(any())).thenReturn(false);
        when(customerRepository.existsByPhone(any())).thenReturn(false);
        when(customerRepository.existsByNationalId(any())).thenReturn(false);
        org.mockito.ArgumentCaptor<Customer> captor = org.mockito.ArgumentCaptor.forClass(Customer.class);
        when(customerMapper.toResponse(any(Customer.class))).thenReturn(
                new CustomerResponse(UUID.randomUUID(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.ACTIVE, BigDecimal.valueOf(5000), null));

        service.create(validRequest(null));

        org.mockito.Mockito.verify(customerRepository).save(captor.capture());
        assertThat(captor.getValue().getLoanLimit()).isEqualByComparingTo("5000");
    }

    @Test
    void create_rejectsDuplicateEmail() {
        when(customerRepository.existsByEmail("amara@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest(BigDecimal.TEN)))
                .isInstanceOf(BusinessRuleException.class);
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
        when(customerMapper.toResponse(customer)).thenReturn(
                new CustomerResponse(customer.getId(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.SUSPENDED, BigDecimal.valueOf(5000), null));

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
        when(customerMapper.toResponse(customer)).thenReturn(
                new CustomerResponse(customer.getId(), "Amara", "Diallo", "amara@example.com",
                        "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                        CustomerStatus.ACTIVE, BigDecimal.valueOf(20000), null));

        service.updateLoanLimit(customer.getId(), new UpdateLoanLimitRequest(BigDecimal.valueOf(20000)));

        assertThat(customer.getLoanLimit()).isEqualByComparingTo("20000");
    }
}
