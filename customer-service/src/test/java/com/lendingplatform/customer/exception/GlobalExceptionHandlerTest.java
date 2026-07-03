package com.lendingplatform.customer.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private MethodArgumentNotValidException methodArgumentNotValidException;

    @Mock
    private BindingResult bindingResult;

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleNotFound_returnsNotFoundResponse() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers/123");
        ResourceNotFoundException ex = new ResourceNotFoundException("Customer not found");

        ResponseEntity<ErrorResponse> response = handler.handleNotFound(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(404);
        assertThat(response.getBody().error()).isEqualTo("Not Found");
        assertThat(response.getBody().message()).isEqualTo("Customer not found");
        assertThat(response.getBody().path()).isEqualTo("/api/v1/customers/123");
    }

    @Test
    void handleBusinessRule_returnsConflictResponse() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers");
        BusinessRuleException ex = new BusinessRuleException("Duplicate email");

        ResponseEntity<ErrorResponse> response = handler.handleBusinessRule(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().error()).isEqualTo("Conflict");
        assertThat(response.getBody().message()).isEqualTo("Duplicate email");
    }

    @Test
    void handleForbidden_returnsForbiddenResponse() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers/123/status");
        ForbiddenException ex = new ForbiddenException("this operation requires the ADMIN role");

        ResponseEntity<ErrorResponse> response = handler.handleForbidden(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(403);
        assertThat(response.getBody().error()).isEqualTo("Forbidden");
        assertThat(response.getBody().message()).isEqualTo("this operation requires the ADMIN role");
    }

    @Test
    void handleOptimisticLock_returnsConflictResponse() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers/123/loan-limit");
        ObjectOptimisticLockingFailureException ex =
                new ObjectOptimisticLockingFailureException("Customer", "123");

        ResponseEntity<ErrorResponse> response = handler.handleOptimisticLock(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(409);
        assertThat(response.getBody().error()).isEqualTo("Conflict");
        assertThat(response.getBody().message()).isEqualTo("this customer was modified concurrently, please retry");
    }

    @Test
    void handleValidation_returnsFirstFieldErrorMessage() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers");
        when(methodArgumentNotValidException.getBindingResult()).thenReturn(bindingResult);
        FieldError fieldError = new FieldError("customerRequest", "email", "must not be blank");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        ResponseEntity<ErrorResponse> response = handler.handleValidation(methodArgumentNotValidException, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("email must not be blank");
    }

    @Test
    void handleValidation_fallsBackToDefaultMessageWhenNoFieldErrors() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers");
        when(methodArgumentNotValidException.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());

        ResponseEntity<ErrorResponse> response = handler.handleValidation(methodArgumentNotValidException, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("Validation failed");
    }

    @Test
    void handleUnexpected_returnsInternalServerErrorWithGenericMessage() {
        when(request.getRequestURI()).thenReturn("/api/v1/customers");
        RuntimeException ex = new NullPointerException("boom, something we never expected");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("an unexpected error occurred");
        assertThat(response.getBody().message()).doesNotContain("boom");
    }
}
