package com.lendingplatform.customer.service;

import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import java.util.List;
import java.util.UUID;

public interface CustomerService {

    /**
     * idempotencyKey is optional (null when the caller didn't supply one). When present, a
     * repeated call with the same key returns the original response instead of creating a
     * duplicate customer or failing on the email/phone/nationalId uniqueness constraints.
     */
    CustomerResponse create(CustomerRequest request, String idempotencyKey);

    CustomerResponse getById(UUID id);

    List<CustomerResponse> list();

    CustomerResponse updateStatus(UUID id, UpdateStatusRequest request);

    CustomerResponse updateLoanLimit(UUID id, UpdateLoanLimitRequest request);

    CreditProfileResponse getCreditProfile(UUID customerId);
}
