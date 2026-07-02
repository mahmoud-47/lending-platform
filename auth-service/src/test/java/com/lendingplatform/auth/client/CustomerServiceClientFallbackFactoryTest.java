package com.lendingplatform.auth.client;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.auth.dto.CreateCustomerRequest;
import com.lendingplatform.auth.exception.ServiceUnavailableException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CustomerServiceClientFallbackFactoryTest {

    @Test
    void create_returnsClientThatThrowsServiceUnavailableWrappingCause() {
        CustomerServiceClientFallbackFactory factory = new CustomerServiceClientFallbackFactory();
        RuntimeException cause = new RuntimeException("connection refused");
        CustomerServiceClient fallbackClient = factory.create(cause);

        CreateCustomerRequest request = new CreateCustomerRequest(
                "Amara", "Diallo", "amara@example.com", "+221700000000", "NID123",
                LocalDate.of(1990, 1, 1), "Dakar");

        assertThatThrownBy(() -> fallbackClient.createCustomer(request, null))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasCause(cause);
    }
}
