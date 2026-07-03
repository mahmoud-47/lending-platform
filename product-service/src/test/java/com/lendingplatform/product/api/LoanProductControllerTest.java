package com.lendingplatform.product.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.product.domain.BillingCycleType;
import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.domain.TenureType;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.service.LoanProductService;
import java.math.BigDecimal;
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
class LoanProductControllerTest {

    @Mock
    private LoanProductService loanProductService;

    private LoanProductController controller;

    @BeforeEach
    void setUp() {
        controller = new LoanProductController(loanProductService);
    }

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
                List.of(new ProductFeeRequest(FeeType.SERVICE_FEE, ChargeMode.PERCENTAGE, null, BigDecimal.valueOf(2.5), null)));
    }

    private LoanProductResponse response(UUID id) {
        return new LoanProductResponse(
                id, "QuickLoan30D", "desc", BigDecimal.valueOf(500), BigDecimal.valueOf(5000),
                TenureType.DAYS, TenureStructure.FIXED, 30, null, null, RepaymentStructure.LUMP_SUM, null,
                BillingCycleType.INDIVIDUAL, true, List.of(), null, null);
    }

    @Test
    void create_returnsCreatedWithBody() {
        LoanProductRequest request = validRequest();
        LoanProductResponse expected = response(UUID.randomUUID());
        when(loanProductService.create(request)).thenReturn(expected);

        ResponseEntity<LoanProductResponse> result = controller.create(request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(result.getBody()).isEqualTo(expected);
    }

    @Test
    void getById_returnsOkWithBody() {
        UUID id = UUID.randomUUID();
        LoanProductResponse expected = response(id);
        when(loanProductService.getById(id)).thenReturn(expected);

        ResponseEntity<LoanProductResponse> result = controller.getById(id);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(expected);
    }

    @Test
    void list_returnsOkWithBody() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<LoanProductResponse> expected = new PageImpl<>(List.of(response(UUID.randomUUID())));
        when(loanProductService.list(true, pageable)).thenReturn(expected);

        ResponseEntity<Page<LoanProductResponse>> result = controller.list(true, pageable);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(expected);
    }

    @Test
    void update_returnsOkWithBody() {
        UUID id = UUID.randomUUID();
        LoanProductRequest request = validRequest();
        LoanProductResponse expected = response(id);
        when(loanProductService.update(id, request)).thenReturn(expected);

        ResponseEntity<LoanProductResponse> result = controller.update(id, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(result.getBody()).isEqualTo(expected);
    }

    @Test
    void deactivate_returnsNoContentAndDelegatesToService() {
        UUID id = UUID.randomUUID();

        ResponseEntity<Void> result = controller.deactivate(id);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(result.getBody()).isNull();
        verify(loanProductService).deactivate(id);
    }
}
