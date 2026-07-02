package com.lendingplatform.loan.client;

import com.lendingplatform.loan.exception.ServiceUnavailableException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class CustomerServiceClientFallbackFactory implements FallbackFactory<CustomerServiceClient> {

    @Override
    public CustomerServiceClient create(Throwable cause) {
        return id -> {
            throw new ServiceUnavailableException("customer-service is unavailable, cannot validate customer " + id, cause);
        };
    }
}
