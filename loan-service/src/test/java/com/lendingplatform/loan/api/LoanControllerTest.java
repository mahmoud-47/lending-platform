package com.lendingplatform.loan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentChannel;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.dto.RepaymentRequest;
import com.lendingplatform.loan.service.LoanService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class LoanControllerTest {

    @Mock
    private LoanService loanService;

    private LoanController controller;

    @BeforeEach
    void setUp() {
        controller = new LoanController(loanService);
    }

    private LoanResponse sampleResponse(UUID id) {
        return new LoanResponse(
                id, "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000), LoanStatus.OPEN, RepaymentStructure.LUMP_SUM,
                BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30, Instant.now(),
                LocalDate.now().plusDays(30), LocalDate.now().plusDays(30), List.of());
    }

    @Test
    void disburse_returnsCreatedWithBody() {
        DisburseLoanRequest request = new DisburseLoanRequest(
                UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000), null);
        LoanResponse expected = sampleResponse(UUID.randomUUID());
        when(loanService.disburse(request)).thenReturn(expected);

        ResponseEntity<LoanResponse> response = controller.disburse(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(expected);
        verify(loanService).disburse(request);
    }

    @Test
    void getById_returnsOkWithBody() {
        UUID id = UUID.randomUUID();
        LoanResponse expected = sampleResponse(id);
        when(loanService.getById(id)).thenReturn(expected);

        ResponseEntity<LoanResponse> response = controller.getById(id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expected);
        verify(loanService).getById(id);
    }

    @Test
    void listByCustomer_returnsOkWithBody() {
        UUID customerId = UUID.randomUUID();
        List<LoanResponse> expected = List.of(sampleResponse(UUID.randomUUID()));
        when(loanService.listByCustomer(customerId)).thenReturn(expected);

        ResponseEntity<List<LoanResponse>> response = controller.listByCustomer(customerId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expected);
        verify(loanService).listByCustomer(customerId);
    }

    @Test
    void recordRepayment_returnsOkWithBody() {
        UUID id = UUID.randomUUID();
        RepaymentRequest request = new RepaymentRequest(BigDecimal.valueOf(100), "REF-1", RepaymentChannel.CASH);
        LoanResponse expected = sampleResponse(id);
        when(loanService.recordRepayment(id, request)).thenReturn(expected);

        ResponseEntity<LoanResponse> response = controller.recordRepayment(id, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expected);
        verify(loanService).recordRepayment(id, request);
    }

    @Test
    void cancel_returnsOkWithBody() {
        UUID id = UUID.randomUUID();
        LoanResponse expected = sampleResponse(id);
        when(loanService.cancel(id)).thenReturn(expected);

        ResponseEntity<LoanResponse> response = controller.cancel(id);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expected);
        verify(loanService).cancel(id);
    }
}
