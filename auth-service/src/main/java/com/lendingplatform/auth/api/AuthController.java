package com.lendingplatform.auth.api;

import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @SecurityRequirements
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @SecurityRequirements
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * The caller's identity comes from X-User-Id, a header the API Gateway forwards after
     * validating the JWT (and always overwrites, so a client-supplied value can't spoof it).
     * Hidden from the OpenAPI doc since it's an internal gateway/service contract, not something
     * an API consumer should ever set themselves - identity here comes from the Authorize token.
     * Idempotency-Key is optional but recommended: this call fans out to customer-service, so
     * supplying the same key on a retry (e.g. after a client-side timeout) returns the original
     * customer instead of risking a duplicate.
     */
    @PostMapping("/me/complete-profile")
    public ResponseEntity<AuthResponse> completeProfile(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") UUID userId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CompleteProfileRequest request) {
        return ResponseEntity.ok(authService.completeProfile(userId, request, idempotencyKey));
    }
}
