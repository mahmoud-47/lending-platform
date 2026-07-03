package com.lendingplatform.product.exception;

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

    @Mock
    private MethodParameter methodParameter;

    @Mock
    private BindingResult bindingResult;

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @BeforeEach
    void setUp() {
        when(request.getRequestURI()).thenReturn("/api/v1/products");
    }

    @Test
    void handleNotFound_returnsNotFoundWithMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("product not found");

        ResponseEntity<ErrorResponse> result = handler.handleNotFound(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().message()).isEqualTo("product not found");
        assertThat(result.getBody().status()).isEqualTo(404);
        assertThat(result.getBody().path()).isEqualTo("/api/v1/products");
    }

    @Test
    void handleBusinessRule_returnsConflictWithMessage() {
        BusinessRuleException ex = new BusinessRuleException("duplicate product name");

        ResponseEntity<ErrorResponse> result = handler.handleBusinessRule(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().message()).isEqualTo("duplicate product name");
        assertThat(result.getBody().status()).isEqualTo(409);
        assertThat(result.getBody().path()).isEqualTo("/api/v1/products");
    }

    @Test
    void handleValidation_returnsBadRequestWithFirstFieldErrorMessage() {
        FieldError fieldError = new FieldError("loanProductRequest", "minAmount", "must not be null");
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponse> result = handler.handleValidation(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().message()).isEqualTo("minAmount must not be null");
        assertThat(result.getBody().path()).isEqualTo("/api/v1/products");
    }

    @Test
    void handleValidation_fallsBackToDefaultMessageWhenNoFieldErrors() {
        when(bindingResult.getFieldErrors()).thenReturn(List.of());
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(methodParameter, bindingResult);

        ResponseEntity<ErrorResponse> result = handler.handleValidation(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().message()).isEqualTo("Validation failed");
    }

    @Test
    void handleUnexpected_returnsInternalServerErrorWithGenericMessage() {
        RuntimeException ex = new NullPointerException("boom, something we never expected");

        ResponseEntity<ErrorResponse> result = handler.handleUnexpected(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().message()).isEqualTo("an unexpected error occurred");
        assertThat(result.getBody().message()).doesNotContain("boom");
    }
}
