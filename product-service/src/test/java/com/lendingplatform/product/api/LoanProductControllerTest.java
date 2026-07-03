package com.lendingplatform.product.api;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.exception.ResourceNotFoundException;
import com.lendingplatform.product.service.LoanProductService;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LoanProductController.class)
class LoanProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private LoanProductService loanProductService;

    private LoanProductRequest validRequest() {
        return new LoanProductRequest(
                "QuickLoan30D",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null,
                        null, null)));
    }

    private LoanProductResponse response(UUID id) {
        return new LoanProductResponse(
                id, "QuickLoan30D", "desc", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL, true, List.of(), null, null);
    }

    @Test
    void create_returnsCreatedWithBody() throws Exception {
        LoanProductRequest request = validRequest();
        UUID id = UUID.randomUUID();
        LoanProductResponse expected = response(id);
        when(loanProductService.create(any(LoanProductRequest.class))).thenReturn(expected);

        mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header().string("Location", endsWith("/api/v1/products/" + id)))
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.name", is("QuickLoan30D")))
                .andExpect(jsonPath("$.active", is(true)));

        verify(loanProductService).create(any(LoanProductRequest.class));
    }

    @Test
    void create_returnsBadRequestWhenNameIsBlank() throws Exception {
        LoanProductRequest invalid = new LoanProductRequest(
                " ",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null,
                        null, null)));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path", is("/api/v1/products")));

        verify(loanProductService, never()).create(any());
    }

    @Test
    void create_returnsBadRequestWhenFeesIsEmpty() throws Exception {
        LoanProductRequest invalid = new LoanProductRequest(
                "QuickLoan30D",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of());

        mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verify(loanProductService, never()).create(any());
    }

    @Test
    void create_returnsBadRequestWhenFeeRateExceedsMax() throws Exception {
        LoanProductRequest invalid = new LoanProductRequest(
                "QuickLoan30D",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(999999999), null, null,
                        null, null, null)));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verify(loanProductService, never()).create(any());
    }

    @Test
    void create_returnsBadRequestWhenMaxAmountExceedsUpperBound() throws Exception {
        LoanProductRequest invalid = new LoanProductRequest(
                "QuickLoan30D",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(999999999),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null,
                        null, null)));

        mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verify(loanProductService, never()).create(any());
    }

    @Test
    void create_withCustomerRole_returnsForbidden() throws Exception {
        LoanProductRequest request = validRequest();

        mockMvc.perform(post("/api/v1/products")
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(loanProductService, never()).create(any());
    }

    @Test
    void create_missingRoleHeader_returnsBadRequest() throws Exception {
        LoanProductRequest request = validRequest();

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(loanProductService, never()).create(any());
    }

    @Test
    void getById_returnsOkWithBody() throws Exception {
        UUID id = UUID.randomUUID();
        LoanProductResponse expected = response(id);
        when(loanProductService.getById(id)).thenReturn(expected);

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id.toString())))
                .andExpect(jsonPath("$.name", is("QuickLoan30D")));
    }

    @Test
    void getById_returnsNotFoundWhenServiceThrows() throws Exception {
        UUID id = UUID.randomUUID();
        when(loanProductService.getById(id)).thenThrow(new ResourceNotFoundException("product not found"));

        mockMvc.perform(get("/api/v1/products/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.error", is("Not Found")))
                .andExpect(jsonPath("$.message", is("product not found")))
                .andExpect(jsonPath("$.path", is("/api/v1/products/" + id)));
    }

    @Test
    void list_appliesDefaultActiveOnlyAndDefaultPageSizeWhenNoParamsGiven() throws Exception {
        Page<LoanProductResponse> page = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(loanProductService.list(anyBoolean(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk());

        org.mockito.ArgumentCaptor<Pageable> pageableCaptor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(loanProductService).list(eq(true), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        org.assertj.core.api.Assertions.assertThat(captured.getPageSize()).isEqualTo(20);
        org.assertj.core.api.Assertions.assertThat(captured.getPageNumber()).isEqualTo(0);
    }

    @Test
    void list_appliesExplicitActiveOnlyAndPagingParams() throws Exception {
        Page<LoanProductResponse> page = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(loanProductService.list(anyBoolean(), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/products")
                        .param("activeOnly", "false")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().isOk());

        org.mockito.ArgumentCaptor<Pageable> pageableCaptor = org.mockito.ArgumentCaptor.forClass(Pageable.class);
        verify(loanProductService).list(eq(false), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        org.assertj.core.api.Assertions.assertThat(captured.getPageSize()).isEqualTo(5);
        org.assertj.core.api.Assertions.assertThat(captured.getPageNumber()).isEqualTo(1);
    }

    @Test
    void update_returnsOkWithBody() throws Exception {
        UUID id = UUID.randomUUID();
        LoanProductRequest request = validRequest();
        LoanProductResponse expected = response(id);
        when(loanProductService.update(eq(id), any(LoanProductRequest.class))).thenReturn(expected);

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id.toString())));

        verify(loanProductService).update(eq(id), any(LoanProductRequest.class));
    }

    @Test
    void update_returnsBadRequestWhenRequestIsInvalid() throws Exception {
        UUID id = UUID.randomUUID();
        LoanProductRequest invalid = new LoanProductRequest(
                "",
                "desc",
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(5000),
                TenureType.DAYS,
                TenureStructure.FIXED,
                30,
                null,
                null,
                RepaymentStructure.LUMP_SUM,
                null,
                BillingCycleType.INDIVIDUAL,
                List.of(new ProductFeeRequest(
                        FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null, null, null,
                        null, null)));

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status", is(400)));

        verify(loanProductService, never()).update(any(), any());
    }

    @Test
    void update_withCustomerRole_returnsForbidden() throws Exception {
        UUID id = UUID.randomUUID();
        LoanProductRequest request = validRequest();

        mockMvc.perform(put("/api/v1/products/{id}", id)
                        .header("X-User-Role", "CUSTOMER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(loanProductService, never()).update(any(), any());
    }

    @Test
    void deactivate_returnsNoContentAndDelegatesToService() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/products/{id}", id).header("X-User-Role", "ADMIN"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(loanProductService).deactivate(id);
    }

    @Test
    void deactivate_withCustomerRole_returnsForbidden() throws Exception {
        UUID id = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/products/{id}", id).header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verify(loanProductService, never()).deactivate(any());
    }
}
