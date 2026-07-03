package com.lendingplatform.product.api;

import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import com.lendingplatform.product.security.RoleGuard;
import com.lendingplatform.product.service.LoanProductService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/products")
public class LoanProductController {

    private final LoanProductService loanProductService;

    public LoanProductController(LoanProductService loanProductService) {
        this.loanProductService = loanProductService;
    }

    @PostMapping
    public ResponseEntity<LoanProductResponse> create(
            @RequestHeader("X-User-Role") String userRole, @Valid @RequestBody LoanProductRequest request) {
        RoleGuard.requireAdmin(userRole);
        LoanProductResponse response = loanProductService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(loanProductService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<LoanProductResponse>> list(
            @RequestParam(defaultValue = "true") boolean activeOnly,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(loanProductService.list(activeOnly, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<LoanProductResponse> update(
            @RequestHeader("X-User-Role") String userRole,
            @PathVariable UUID id,
            @Valid @RequestBody LoanProductRequest request) {
        RoleGuard.requireAdmin(userRole);
        return ResponseEntity.ok(loanProductService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@RequestHeader("X-User-Role") String userRole, @PathVariable UUID id) {
        RoleGuard.requireAdmin(userRole);
        loanProductService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
