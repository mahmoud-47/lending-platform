package com.lendingplatform.loan.client;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.loan.exception.ServiceUnavailableException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProductServiceClientFallbackFactoryTest {

    @Test
    void create_returnsClientThatThrowsServiceUnavailableExceptionWithOriginalCause() {
        ProductServiceClientFallbackFactory factory = new ProductServiceClientFallbackFactory();
        RuntimeException cause = new RuntimeException("boom");
        UUID productId = UUID.randomUUID();

        ProductServiceClient client = factory.create(cause);

        assertThatThrownBy(() -> client.getProduct(productId))
                .isInstanceOf(ServiceUnavailableException.class)
                .hasCause(cause)
                .hasMessageContaining(productId.toString());
    }
}
