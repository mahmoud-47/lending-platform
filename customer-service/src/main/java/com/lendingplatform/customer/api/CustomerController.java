package com.lendingplatform.customer.api;

import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import com.lendingplatform.customer.security.RoleGuard;
import com.lendingplatform.customer.service.CustomerService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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
        CustomerResponse response = customerService.create(request, idempotencyKey);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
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
            @RequestHeader("X-User-Role") String userRole,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStatusRequest request) {
        RoleGuard.requireAdmin(userRole);
        return ResponseEntity.ok(customerService.updateStatus(id, request));
    }

    @PatchMapping("/{id}/loan-limit")
    public ResponseEntity<CustomerResponse> updateLoanLimit(
            @RequestHeader("X-User-Role") String userRole,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLoanLimitRequest request) {
        RoleGuard.requireAdmin(userRole);
        return ResponseEntity.ok(customerService.updateLoanLimit(id, request));
    }

    @GetMapping("/{id}/credit-profile")
    public ResponseEntity<CreditProfileResponse> getCreditProfile(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.getCreditProfile(id));
    }
}
