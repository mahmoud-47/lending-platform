package com.lendingplatform.customer.api;

import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import com.lendingplatform.customer.service.CustomerService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    /**
     * Idempotency-Key is optional. Supplying it makes a retried request (e.g. after a client
     * timeout) return the original customer instead of failing on the uniqueness constraints
     * or creating a duplicate record.
     */
    @PostMapping
    public ResponseEntity<CustomerResponse> create(
            @Valid @RequestBody CustomerRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        return ResponseEntity.status(HttpStatus.CREATED).body(customerService.create(request, idempotencyKey));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<CustomerResponse>> list(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(customerService.list(pageable));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<CustomerResponse> updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateStatusRequest request) {
        return ResponseEntity.ok(customerService.updateStatus(id, request));
    }

    @PatchMapping("/{id}/loan-limit")
    public ResponseEntity<CustomerResponse> updateLoanLimit(
            @PathVariable UUID id, @Valid @RequestBody UpdateLoanLimitRequest request) {
        return ResponseEntity.ok(customerService.updateLoanLimit(id, request));
    }

    @GetMapping("/{id}/credit-profile")
    public ResponseEntity<CreditProfileResponse> getCreditProfile(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.getCreditProfile(id));
    }
}
