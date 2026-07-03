package com.lendingplatform.auth.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        when(request.getRequestURI()).thenReturn("/auth/login");
    }

    @Test
    void handleNotFound_returnsNotFoundWithMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("user not found");

        ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(response.getBody().error()).isEqualTo(HttpStatus.NOT_FOUND.getReasonPhrase());
        assertThat(response.getBody().message()).isEqualTo("user not found");
        assertThat(response.getBody().path()).isEqualTo("/auth/login");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void handleBusinessRule_returnsConflictWithMessage() {
        BusinessRuleException ex = new BusinessRuleException("username already taken");

        ResponseEntity<ErrorResponse> response = handler.handleBusinessRule(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().message()).isEqualTo("username already taken");
        assertThat(response.getBody().path()).isEqualTo("/auth/login");
    }

    @Test
    void handleInvalidCredentials_returnsUnauthorizedWithMessage() {
        InvalidCredentialsException ex = new InvalidCredentialsException("bad credentials");

        ResponseEntity<ErrorResponse> response = handler.handleInvalidCredentials(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().message()).isEqualTo("bad credentials");
    }

    @Test
    void handleServiceUnavailable_returnsServiceUnavailableWithMessage() {
        ServiceUnavailableException ex =
                new ServiceUnavailableException("customer-service is unavailable", new RuntimeException("boom"));

        ResponseEntity<ErrorResponse> response = handler.handleServiceUnavailable(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().message()).isEqualTo("customer-service is unavailable");
    }

    @Test
    void handleValidation_returnsBadRequestWithFirstFieldError() {
        ValidationTarget target = new ValidationTarget();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "request");
        bindingResult.rejectValue("username", "invalid", "must not be blank");
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).contains("must not be blank");
        assertThat(response.getBody().path()).isEqualTo("/auth/login");
    }

    @Test
    void handleUnexpected_returnsInternalServerErrorWithGenericMessage() {
        RuntimeException ex = new NullPointerException("boom, something we never expected");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        // The real exception message must never leak to the caller.
        assertThat(response.getBody().message()).isEqualTo("an unexpected error occurred");
        assertThat(response.getBody().message()).doesNotContain("boom");
    }

    public static class ValidationTarget {
        private String username;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }
    }

    @Test
    void handleValidation_fallsBackToDefaultMessageWhenNoFieldErrors() {
        Object target = new Object();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "request");
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(null, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("Validation failed");
    }
}
