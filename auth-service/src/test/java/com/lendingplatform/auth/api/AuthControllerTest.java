package com.lendingplatform.auth.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.auth.domain.Role;
import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.service.AuthService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private AuthController authController;

    @BeforeEach
    void setUp() {
        authController = new AuthController(authService);
    }

    @Test
    void register_returnsCreatedWithBody() {
        RegisterRequest request = new RegisterRequest("amara", "password123");
        AuthResponse expected = new AuthResponse("token123", Role.CUSTOMER, null);
        when(authService.register(request)).thenReturn(expected);

        ResponseEntity<AuthResponse> response = authController.register(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isEqualTo(expected);
    }

    @Test
    void login_returnsOkWithBody() {
        LoginRequest request = new LoginRequest("amara", "password123");
        AuthResponse expected = new AuthResponse("token123", Role.CUSTOMER, null);
        when(authService.login(request)).thenReturn(expected);

        ResponseEntity<AuthResponse> response = authController.login(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expected);
    }

    @Test
    void completeProfile_returnsOkWithBody() {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        CompleteProfileRequest request = new CompleteProfileRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");
        AuthResponse expected = new AuthResponse("token456", Role.CUSTOMER, customerId);
        when(authService.completeProfile(userId, request, "idem-key")).thenReturn(expected);

        ResponseEntity<AuthResponse> response = authController.completeProfile(userId, "idem-key", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo(expected);
        verify(authService).completeProfile(userId, request, "idem-key");
    }
}
