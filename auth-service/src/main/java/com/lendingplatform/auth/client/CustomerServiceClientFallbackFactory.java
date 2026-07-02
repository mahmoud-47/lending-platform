package com.lendingplatform.auth.client;

import com.lendingplatform.auth.dto.CreateCustomerRequest;
import com.lendingplatform.auth.dto.CustomerResponse;
import com.lendingplatform.auth.exception.ServiceUnavailableException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

@Component
public class CustomerServiceClientFallbackFactory implements FallbackFactory<CustomerServiceClient> {

    @Override
    public CustomerServiceClient create(Throwable cause) {
        return (request, idempotencyKey) -> {
            throw new ServiceUnavailableException(
                    "customer-service is unavailable, please retry profile completion later", cause);
        };
    }
}
