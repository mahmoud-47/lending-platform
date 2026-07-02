package com.lendingplatform.auth.client;

import com.lendingplatform.auth.dto.CreateCustomerRequest;
import com.lendingplatform.auth.dto.CustomerResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "customer-service", fallbackFactory = CustomerServiceClientFallbackFactory.class)
public interface CustomerServiceClient {

    // idempotencyKey may be null - Feign omits a @RequestHeader argument entirely when it's null,
    // so this stays a no-op pass-through when the original caller didn't supply one.
    @PostMapping("/api/v1/customers")
    CustomerResponse createCustomer(
            @RequestBody CreateCustomerRequest request,
            @RequestHeader("Idempotency-Key") String idempotencyKey);
}
