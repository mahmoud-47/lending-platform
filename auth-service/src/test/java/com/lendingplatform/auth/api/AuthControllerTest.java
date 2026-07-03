package com.lendingplatform.auth.api;

import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendingplatform.auth.domain.Role;
import com.lendingplatform.auth.dto.AuthResponse;
import com.lendingplatform.auth.dto.CompleteProfileRequest;
import com.lendingplatform.auth.dto.LoginRequest;
import com.lendingplatform.auth.dto.RegisterRequest;
import com.lendingplatform.auth.exception.InvalidCredentialsException;
import com.lendingplatform.auth.security.SecurityConfig;
import com.lendingplatform.auth.service.AuthService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @Test
    void register_returnsCreatedWithBody() throws Exception {
        RegisterRequest request = new RegisterRequest("amara", "password123");
        AuthResponse expected = new AuthResponse("token123", Role.CUSTOMER, null);
        when(authService.register(request)).thenReturn(expected);

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("token123"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.customerId").doesNotExist());
    }

    @Test
    void register_blankUsername_returnsBadRequestAndNeverCallsService() throws Exception {
        RegisterRequest request = new RegisterRequest("", "password123");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", notNullValue()))
                .andExpect(jsonPath("$.path").value("/auth/register"));

        verify(authService, never()).register(any());
    }

    @Test
    void register_passwordUnderMinLength_returnsBadRequestAndNeverCallsService() throws Exception {
        RegisterRequest request = new RegisterRequest("amara", "short");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", notNullValue()));

        verify(authService, never()).register(any());
    }

    @Test
    void login_returnsOkWithBody() throws Exception {
        LoginRequest request = new LoginRequest("amara", "password123");
        AuthResponse expected = new AuthResponse("token123", Role.CUSTOMER, null);
        when(authService.login(request)).thenReturn(expected);

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token123"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void login_blankFields_returnsBadRequestAndNeverCallsService() throws Exception {
        LoginRequest request = new LoginRequest("", "");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(authService, never()).login(any());
    }

    @Test
    void login_invalidCredentials_returnsUnauthorized() throws Exception {
        LoginRequest request = new LoginRequest("amara", "wrongpassword");
        when(authService.login(request)).thenThrow(new InvalidCredentialsException("bad credentials"));

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("bad credentials"))
                .andExpect(jsonPath("$.path").value("/auth/login"));
    }

    @Test
    void completeProfile_withUserIdAndIdempotencyKey_returnsOkAndCallsServiceWithExactArgs() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        CompleteProfileRequest request = new CompleteProfileRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");
        AuthResponse expected = new AuthResponse("token456", Role.CUSTOMER, customerId);
        when(authService.completeProfile(eq(userId), eq(request), eq("idem-key"))).thenReturn(expected);

        mockMvc.perform(post("/auth/me/complete-profile")
                        .header("X-User-Id", userId.toString())
                        .header("Idempotency-Key", "idem-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token456"))
                .andExpect(jsonPath("$.customerId").value(customerId.toString()));

        verify(authService).completeProfile(eq(userId), eq(request), eq("idem-key"));
    }

    @Test
    void completeProfile_withoutIdempotencyKey_stillSucceedsAndPassesNullThrough() throws Exception {
        UUID userId = UUID.randomUUID();
        CompleteProfileRequest request = new CompleteProfileRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");
        AuthResponse expected = new AuthResponse("token456", Role.CUSTOMER, UUID.randomUUID());
        when(authService.completeProfile(eq(userId), eq(request), isNull())).thenReturn(expected);

        mockMvc.perform(post("/auth/me/complete-profile")
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(authService).completeProfile(eq(userId), eq(request), isNull());
    }

    @Test
    void completeProfile_missingUserIdHeader_returnsBadRequest() throws Exception {
        CompleteProfileRequest request = new CompleteProfileRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");

        mockMvc.perform(post("/auth/me/complete-profile")
                        .header("Idempotency-Key", "idem-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verify(authService, never()).completeProfile(any(), any(), any());
    }
}
