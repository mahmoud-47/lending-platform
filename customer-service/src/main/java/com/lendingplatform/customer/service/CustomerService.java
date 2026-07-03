package com.lendingplatform.customer.service;

import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CustomerService {

    /**
     * idempotencyKey is optional (null when the caller didn't supply one). When present, a
     * repeated call with the same key returns the original response instead of creating a
     * duplicate customer or failing on the email/phone/nationalId uniqueness constraints.
     */
    CustomerResponse create(CustomerRequest request, String idempotencyKey);

    CustomerResponse getById(UUID id);

    Page<CustomerResponse> list(Pageable pageable);

    CustomerResponse updateStatus(UUID id, UpdateStatusRequest request);

    CustomerResponse updateLoanLimit(UUID id, UpdateLoanLimitRequest request);

    CreditProfileResponse getCreditProfile(UUID customerId);
}
