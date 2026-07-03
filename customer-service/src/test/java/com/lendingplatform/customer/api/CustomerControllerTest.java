package com.lendingplatform.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.customer.domain.CustomerStatus;
import com.lendingplatform.customer.domain.RiskBand;
import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import com.lendingplatform.customer.exception.BusinessRuleException;
import com.lendingplatform.customer.exception.ResourceNotFoundException;
import com.lendingplatform.customer.service.CustomerService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CustomerController.class)
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CustomerService customerService;

    private CustomerRequest sampleRequest() {
        return new CustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000));
    }

    private CustomerResponse sampleResponse(UUID id) {
        return new CustomerResponse(id, "Amara", "Diallo", "amara@example.com",
                "+221700000000", "NID123", LocalDate.of(1990, 1, 1), "Dakar",
                CustomerStatus.ACTIVE, BigDecimal.valueOf(10000), null, RiskBand.LOW);
    }

    @Test
    void create_withIdempotencyKeyHeader_returnsCreatedAndPassesKeyThrough() throws Exception {
        CustomerRequest request = sampleRequest();
        UUID id = UUID.randomUUID();
        when(customerService.create(eq(request), eq("the-key-value"))).thenReturn(sampleResponse(id));

        mockMvc.perform(post("/api/v1/customers")
                        .header("Idempotency-Key", "the-key-value")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/customers/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.email").value("amara@example.com"));

        verify(customerService).create(eq(request), eq("the-key-value"));
    }

    @Test
    void create_withoutIdempotencyKeyHeader_returnsCreatedAndPassesNullThrough() throws Exception {
        CustomerRequest request = sampleRequest();
        UUID id = UUID.randomUUID();
        when(customerService.create(eq(request), isNull())).thenReturn(sampleResponse(id));

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/customers/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()));

        verify(customerService).create(eq(request), isNull());
    }

    @Test
    void create_absurdLoanLimit_returnsBadRequestAndNeverCallsService() throws Exception {
        String invalidJson = objectMapper.writeValueAsString(new CustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(999999999999L)));

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(customerService, never()).create(any(), any());
    }

    @Test
    void create_invalidBody_returnsBadRequestAndNeverCallsService() throws Exception {
        String invalidJson = objectMapper.writeValueAsString(new CustomerRequest(
                "", "Diallo", "not-an-email", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar", BigDecimal.valueOf(10000)));

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", notNullValue()))
                .andExpect(jsonPath("$.path").value("/api/v1/customers"));

        verify(customerService, never()).create(any(), any());
    }

    @Test
    void getById_returnsOkResponse() throws Exception {
        UUID id = UUID.randomUUID();
        when(customerService.getById(id)).thenReturn(sampleResponse(id));

        mockMvc.perform(get("/api/v1/customers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.firstName").value("Amara"));
    }

    @Test
    void getById_notFound_returnsNotFoundWithErrorBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(customerService.getById(id)).thenThrow(new ResourceNotFoundException("Customer not found: " + id));

        mockMvc.perform(get("/api/v1/customers/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Customer not found: " + id))
                .andExpect(jsonPath("$.path").value("/api/v1/customers/" + id));
    }

    @Test
    void list_noParams_usesDefaultPageSizeOfTwenty() throws Exception {
        when(customerService.list(any())).thenReturn(new PageImpl<>(List.of(sampleResponse(UUID.randomUUID()))));
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        mockMvc.perform(get("/api/v1/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());

        verify(customerService).list(captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(0);
        assertThat(pageable.getPageSize()).isEqualTo(20);
    }

    @Test
    void list_withPageAndSizeParams_parsesPageableThrough() throws Exception {
        when(customerService.list(any())).thenReturn(new PageImpl<>(List.of()));
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        mockMvc.perform(get("/api/v1/customers").param("page", "2").param("size", "5"))
                .andExpect(status().isOk());

        verify(customerService).list(captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(5);
    }

    @Test
    void updateStatus_returnsOkResponse() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateStatusRequest request = new UpdateStatusRequest(CustomerStatus.SUSPENDED);
        when(customerService.updateStatus(eq(id), eq(request))).thenReturn(sampleResponse(id));

        mockMvc.perform(patch("/api/v1/customers/{id}/status", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void updateStatus_missingStatus_returnsBadRequestAndNeverCallsService() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(patch("/api/v1/customers/{id}/status", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(customerService, never()).updateStatus(any(), any());
    }

    @Test
    void updateStatus_businessRuleViolation_returnsConflict() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateStatusRequest request = new UpdateStatusRequest(CustomerStatus.BLACKLISTED);
        when(customerService.updateStatus(eq(id), eq(request)))
                .thenThrow(new BusinessRuleException("cannot blacklist a customer with active loans"));

        mockMvc.perform(patch("/api/v1/customers/{id}/status", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("cannot blacklist a customer with active loans"))
                .andExpect(jsonPath("$.path").value("/api/v1/customers/" + id + "/status"));
    }

    @Test
    void updateStatus_withCustomerRole_returnsForbidden() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateStatusRequest request = new UpdateStatusRequest(CustomerStatus.SUSPENDED);

        mockMvc.perform(patch("/api/v1/customers/{id}/status", id)
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(customerService, never()).updateStatus(any(), any());
    }

    @Test
    void updateLoanLimit_returnsOkResponse() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateLoanLimitRequest request = new UpdateLoanLimitRequest(BigDecimal.valueOf(20000));
        when(customerService.updateLoanLimit(eq(id), eq(request))).thenReturn(sampleResponse(id));

        mockMvc.perform(patch("/api/v1/customers/{id}/loan-limit", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void updateLoanLimit_negativeLoanLimit_returnsBadRequestAndNeverCallsService() throws Exception {
        UUID id = UUID.randomUUID();
        String invalidJson = objectMapper.writeValueAsString(new UpdateLoanLimitRequest(BigDecimal.valueOf(-1)));

        mockMvc.perform(patch("/api/v1/customers/{id}/loan-limit", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(customerService, never()).updateLoanLimit(any(), any());
    }

    @Test
    void updateLoanLimit_absurdLoanLimit_returnsBadRequestAndNeverCallsService() throws Exception {
        UUID id = UUID.randomUUID();
        String invalidJson = objectMapper.writeValueAsString(
                new UpdateLoanLimitRequest(BigDecimal.valueOf(999999999999L)));

        mockMvc.perform(patch("/api/v1/customers/{id}/loan-limit", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(customerService, never()).updateLoanLimit(any(), any());
    }

    @Test
    void updateLoanLimit_withCustomerRole_returnsForbidden() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateLoanLimitRequest request = new UpdateLoanLimitRequest(BigDecimal.valueOf(20000));

        mockMvc.perform(patch("/api/v1/customers/{id}/loan-limit", id)
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(customerService, never()).updateLoanLimit(any(), any());
    }

    @Test
    void updateLoanLimit_missingRoleHeader_returnsBadRequest() throws Exception {
        UUID id = UUID.randomUUID();
        UpdateLoanLimitRequest request = new UpdateLoanLimitRequest(BigDecimal.valueOf(20000));

        mockMvc.perform(patch("/api/v1/customers/{id}/loan-limit", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(customerService, never()).updateLoanLimit(any(), any());
    }

    @Test
    void getCreditProfile_returnsOkResponse() throws Exception {
        UUID id = UUID.randomUUID();
        CreditProfileResponse creditProfile = new CreditProfileResponse(
                id, 3, 1, 0, BigDecimal.valueOf(500), 700, RiskBand.LOW, Instant.now());
        when(customerService.getCreditProfile(id)).thenReturn(creditProfile);

        mockMvc.perform(get("/api/v1/customers/{id}/credit-profile", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(id.toString()))
                .andExpect(jsonPath("$.creditScore").value(700));
    }
}
