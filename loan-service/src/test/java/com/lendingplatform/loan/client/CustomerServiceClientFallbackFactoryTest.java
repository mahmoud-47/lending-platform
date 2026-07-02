package com.lendingplatform.loan.client;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.loan.exception.ServiceUnavailableException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomerServiceClientFallbackFactoryTest {

    @Test
    void create_returnsClientThatThrowsServiceUnavailableExceptionWithOriginalCause() {
        CustomerServiceClientFallbackFactory factory = new CustomerServiceClientFallbackFactory();
        RuntimeException cause = new RuntimeException("boom");
        UUID customerId = UUID.randomUUID();

        CustomerServiceClient client = factory.create(cause);

        assertThatThrownBy(() -> client.getCustomer(customerId))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasCause(cause)
                .hasMessageContaining(customerId.toString());
    }
}
