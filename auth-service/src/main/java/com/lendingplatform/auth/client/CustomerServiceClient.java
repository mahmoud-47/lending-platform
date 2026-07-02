package com.lendingplatform.auth.client;

import com.lendingplatform.auth.dto.CreateCustomerRequest;
import com.lendingplatform.auth.dto.CustomerResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "customer-service", fallbackFactory = CustomerServiceClientFallbackFactory.class)
public interface CustomerServiceClient {

    @PostMapping("/api/v1/customers")
    CustomerResponse createCustomer(@RequestBody CreateCustomerRequest request);
}
