package com.lendingplatform.loan.api;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentChannel;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.dto.RepaymentRequest;
import com.lendingplatform.loan.exception.InvalidStateTransitionException;
import com.lendingplatform.loan.exception.ResourceNotFoundException;
import com.lendingplatform.loan.service.LoanService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LoanController.class)
class LoanControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LoanService loanService;

    private LoanResponse sampleResponse(UUID id) {
        return new LoanResponse(
                id, "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000), LoanStatus.OPEN, RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, Instant.now(),
                LocalDate.now().plusDays(30), LocalDate.now().plusDays(30), List.of());
    }

    @Test
    void disburse_validRequest_returnsCreatedWithBody() throws Exception {
        DisburseLoanRequest request = new DisburseLoanRequest(
                UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000), null);
        LoanResponse expected = sampleResponse(UUID.randomUUID());
        when(loanService.disburse(request)).thenReturn(expected);

        mockMvc.perform(post("/api/v1/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(expected.id().toString()))
                .andExpect(jsonPath("$.loanRef").value(expected.loanRef()))
                .andExpect(jsonPath("$.status").value("OPEN"));

        verify(loanService).disburse(request);
    }

    @Test
    void disburse_missingCustomerId_returnsBadRequestAndSkipsService() throws Exception {
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("productId", UUID.randomUUID().toString());
        invalidPayload.put("principalAmount", BigDecimal.valueOf(1000));
        String invalidBody = objectMapper.writeValueAsString(invalidPayload);

        mockMvc.perform(post("/api/v1/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verifyNoInteractions(loanService);
    }

    @Test
    void getById_found_returnsOkWithBody() throws Exception {
        UUID id = UUID.randomUUID();
        LoanResponse expected = sampleResponse(id);
        when(loanService.getById(id)).thenReturn(expected);

        mockMvc.perform(get("/api/v1/loans/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));

        verify(loanService).getById(id);
    }

    @Test
    void getById_notFound_returnsNotFoundErrorBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(loanService.getById(id)).thenThrow(new ResourceNotFoundException("loan " + id + " not found"));

        mockMvc.perform(get("/api/v1/loans/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("loan " + id + " not found"))
                .andExpect(jsonPath("$.path").value("/api/v1/loans/" + id));
    }

    @Test
    void listByCustomer_returnsOkWithList() throws Exception {
        UUID customerId = UUID.randomUUID();
        List<LoanResponse> expected = List.of(sampleResponse(UUID.randomUUID()));
        when(loanService.listByCustomer(customerId)).thenReturn(expected);

        mockMvc.perform(get("/api/v1/loans").param("customerId", customerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(expected.get(0).id().toString()));

        verify(loanService).listByCustomer(customerId);
    }

    @Test
    void recordRepayment_validRequest_returnsOkWithBody() throws Exception {
        UUID id = UUID.randomUUID();
        RepaymentRequest request = new RepaymentRequest(BigDecimal.valueOf(100), "REF-1", RepaymentChannel.CASH);
        LoanResponse expected = sampleResponse(id);
        when(loanService.recordRepayment(id, request)).thenReturn(expected);

        mockMvc.perform(post("/api/v1/loans/{id}/repayments", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));

        verify(loanService).recordRepayment(id, request);
    }

    @Test
    void recordRepayment_negativeAmount_returnsBadRequestAndSkipsService() throws Exception {
        UUID id = UUID.randomUUID();
        String invalidBody = objectMapper.writeValueAsString(
                new RepaymentRequest(BigDecimal.valueOf(-100), "REF-1", RepaymentChannel.CASH));

        mockMvc.perform(post("/api/v1/loans/{id}/repayments", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(loanService, never()).recordRepayment(any(), any());
    }

    @Test
    void cancel_validRequest_returnsOkWithBody() throws Exception {
        UUID id = UUID.randomUUID();
        LoanResponse expected = sampleResponse(id);
        when(loanService.cancel(id)).thenReturn(expected);

        mockMvc.perform(post("/api/v1/loans/{id}/cancel", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));

        verify(loanService).cancel(id);
    }

    @Test
    void cancel_invalidStateTransition_returnsConflictErrorBody() throws Exception {
        UUID id = UUID.randomUUID();
        when(loanService.cancel(id)).thenThrow(new InvalidStateTransitionException("loan " + id + " cannot be cancelled"));

        mockMvc.perform(post("/api/v1/loans/{id}/cancel", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("loan " + id + " cannot be cancelled"));
    }
}
