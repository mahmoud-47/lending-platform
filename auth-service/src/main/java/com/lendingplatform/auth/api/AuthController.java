package com.lendingplatform.auth.api;

import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.service.AuthService;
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
     * validating the JWT. This service never re-validates the token itself.
     */
    @PostMapping("/me/complete-profile")
    public ResponseEntity<AuthResponse> completeProfile(
            @RequestHeader("X-User-Id") UUID userId, @Valid @RequestBody CompleteProfileRequest request) {
        return ResponseEntity.ok(authService.completeProfile(userId, request));
    }
}
