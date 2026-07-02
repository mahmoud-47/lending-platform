package com.lendingplatform.loan.client;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "customer-service", fallbackFactory = CustomerServiceClientFallbackFactory.class)
public interface CustomerServiceClient {

    @GetMapping("/api/v1/customers/{id}")
    CustomerResponse getCustomer(@PathVariable("id") UUID id);
}
