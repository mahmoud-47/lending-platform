package com.lendingplatform.loan.api;

import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.dto.RepaymentRequest;
import com.lendingplatform.loan.service.LoanService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    public ResponseEntity<LoanResponse> disburse(@Valid @RequestBody DisburseLoanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(loanService.disburse(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(loanService.getById(id));
    }

    @GetMapping
    public ResponseEntity<List<LoanResponse>> listByCustomer(@RequestParam UUID customerId) {
        return ResponseEntity.ok(loanService.listByCustomer(customerId));
    }

    @PostMapping("/{id}/repayments")
    public ResponseEntity<LoanResponse> recordRepayment(
            @PathVariable UUID id, @Valid @RequestBody RepaymentRequest request) {
        return ResponseEntity.ok(loanService.recordRepayment(id, request));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<LoanResponse> cancel(@PathVariable UUID id) {
        return ResponseEntity.ok(loanService.cancel(id));
    }
}
