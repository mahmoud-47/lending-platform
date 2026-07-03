package com.lendingplatform.notification.exception;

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
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private MethodArgumentNotValidException validationException;

    @Mock
    private BindingResult bindingResult;

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @BeforeEach
    void setUp() {
        when(request.getRequestURI()).thenReturn("/api/v1/notification-rules");
    }

    @Test
    void handleNotFoundReturns404WithMessage() {
        ResourceNotFoundException ex = new ResourceNotFoundException("notification rule not found");

        ResponseEntity<ErrorResponse> result = handler.handleNotFound(ex, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().status()).isEqualTo(404);
        assertThat(result.getBody().message()).isEqualTo("notification rule not found");
        assertThat(result.getBody().path()).isEqualTo("/api/v1/notification-rules");
    }

    @Test
    void handleValidationReturns400WithFirstFieldError() {
        FieldError fieldError = new FieldError("request", "bodyTemplate", "must not be blank");
        when(validationException.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        ResponseEntity<ErrorResponse> result = handler.handleValidation(validationException, request);

        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(result.getBody()).isNotNull();
        assertThat(result.getBody().message()).isEqualTo("bodyTemplate must not be blank");
    }

    @Test
    void handleValidationFallsBackWhenNoFieldErrors() {
        when(validationException.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());

        ResponseEntity<ErrorResponse> result = handler.handleValidation(validationException, request);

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
