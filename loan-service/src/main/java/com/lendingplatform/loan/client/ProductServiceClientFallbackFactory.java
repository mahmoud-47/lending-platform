package com.lendingplatform.loan.client;

import com.lendingplatform.loan.exception.ServiceUnavailableException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class ProductServiceClientFallbackFactory implements FallbackFactory<ProductServiceClient> {

    @Override
    public ProductServiceClient create(Throwable cause) {
        return id -> {
            throw new ServiceUnavailableException("product-service is unavailable, cannot validate product " + id, cause);
        };
    }
}
