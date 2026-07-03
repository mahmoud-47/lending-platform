package com.lendingplatform.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lendingplatform.customer.domain.CustomerStatus;
import com.lendingplatform.customer.domain.RiskBand;
import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import com.lendingplatform.customer.service.CustomerService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {

    @Mock
    private CustomerService customerService;

    private CustomerController controller;

    @BeforeEach
    void setUp() {
        controller = new CustomerController(customerService);
    }

    private CustomerResponse sampleResponse(UUID id) {
        return new CustomerResponse(id, "Amara", "Diallo", "amara@example.com",
                "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                CustomerStatus.ACTIVE, BigDecimal.valueOf(10000), null, RiskBand.LOW);
    }

    @Test
    void create_returnsCreatedResponse() {
        CustomerRequest request = new CustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
        UUID id = UUID.randomUUID();
        when(customerService.create(request, null)).thenReturn(sampleResponse(id));

        ResponseEntity<CustomerResponse> response = controller.create(request, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(id);
    }

    @Test
    void create_passesIdempotencyKeyThrough() {
        CustomerRequest request = new CustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
        UUID id = UUID.randomUUID();
        when(customerService.create(request, "idem-key-1")).thenReturn(sampleResponse(id));

        ResponseEntity<CustomerResponse> response = controller.create(request, "idem-key-1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().id()).isEqualTo(id);
    }

    @Test
    void getById_returnsOkResponse() {
        UUID id = UUID.randomUUID();
        when(customerService.getById(id)).thenReturn(sampleResponse(id));

        ResponseEntity<CustomerResponse> response = controller.getById(id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isEqualTo(id);
    }

    @Test
    void list_returnsOkResponseWithCustomers() {
        UUID id = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);
        when(customerService.list(pageable)).thenReturn(new PageImpl<>(List.of(sampleResponse(id))));

        ResponseEntity<Page<CustomerResponse>> response = controller.list(pageable);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
    }

    @Test
    void updateStatus_returnsOkResponse() {
        UUID id = UUID.randomUUID();
        UpdateStatusRequest request = new UpdateStatusRequest(CustomerStatus.SUSPENDED);
        when(customerService.updateStatus(id, request)).thenReturn(sampleResponse(id));

        ResponseEntity<CustomerResponse> response = controller.updateStatus(id, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    void updateLoanLimit_returnsOkResponse() {
        UUID id = UUID.randomUUID();
        UpdateLoanLimitRequest request = new UpdateLoanLimitRequest(BigDecimal.valueOf(20000));
        when(customerService.updateLoanLimit(id, request)).thenReturn(sampleResponse(id));

        ResponseEntity<CustomerResponse> response = controller.updateLoanLimit(id, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
    }

    @Test
    void getCreditProfile_returnsOkResponse() {
        UUID id = UUID.randomUUID();
        CreditProfileResponse creditProfile = new CreditProfileResponse(
                id, 3, 1, 0, BigDecimal.valueOf(500), 700, RiskBand.LOW, Instant.now());
        when(customerService.getCreditProfile(id)).thenReturn(creditProfile);

        ResponseEntity<CreditProfileResponse> response = controller.getCreditProfile(id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(creditProfile);
    }
}
