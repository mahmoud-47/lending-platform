package com.lendingplatform.loan.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleNotFound_returns404WithMessageAndPath() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans/123");
        ResourceNotFoundException ex = new ResourceNotFoundException("loan not found");

        ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().message()).isEqualTo("loan not found");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/loans/123");
    }

    @Test
    void handleBusinessRule_returns409WithMessageAndPath() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans/123");
        BusinessRuleException ex = new BusinessRuleException("loan limit exceeded");

        ResponseEntity<ErrorResponse> response = handler.handleBusinessRule(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("loan limit exceeded");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/loans/123");
    }

    @Test
    void handleInvalidStateTransition_returns409WithMessageAndPath() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans/123/cancel");
        InvalidStateTransitionException ex = new InvalidStateTransitionException("cannot transition from CLOSED to OPEN");

        ResponseEntity<ErrorResponse> response = handler.handleInvalidStateTransition(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().message()).isEqualTo("cannot transition from CLOSED to OPEN");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/loans/123/cancel");
    }

    @Test
    void handleServiceUnavailable_returns503WithMessageAndPath() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans");
        ServiceUnavailableException ex = new ServiceUnavailableException(
                "product-service is unavailable", new RuntimeException("timeout"));

        ResponseEntity<ErrorResponse> response = handler.handleServiceUnavailable(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(503);
        assertThat(response.getBody().message()).isEqualTo("product-service is unavailable");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/loans");
    }

    @Test
    void handleValidation_returnsFieldErrorMessageWhenFieldErrorsPresent() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans");
        BindingResult bindingResult = org.mockito.Mockito.mock(BindingResult.class);
        MethodParameter methodParameter = org.mockito.Mockito.mock(MethodParameter.class);
        FieldError fieldError = new FieldError("disburseLoanRequest", "principalAmount", "must not be null");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(400);
        assertThat(response.getBody().message()).isEqualTo("principalAmount must not be null");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/loans");
    }

    @Test
    void handleValidation_fallsBackToDefaultMessageWhenNoFieldErrors() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans");
        BindingResult bindingResult = org.mockito.Mockito.mock(BindingResult.class);
        MethodParameter methodParameter = org.mockito.Mockito.mock(MethodParameter.class);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Validation failed");
    }

    @Test
    void handleUnexpected_returnsInternalServerErrorWithGenericMessage() {
        when(request.getRequestURI()).thenReturn("/api/v1/loans");
        RuntimeException ex = new NullPointerException("boom, something we never expected");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("an unexpected error occurred");
        assertThat(response.getBody().message()).doesNotContain("boom");
    }
}
