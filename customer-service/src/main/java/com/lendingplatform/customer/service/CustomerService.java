package com.lendingplatform.customer.service;

import com.lendingplatform.customer.dto.CreditProfileResponse;
import com.lendingplatform.customer.dto.CustomerRequest;
import com.lendingplatform.customer.dto.CustomerResponse;
import com.lendingplatform.customer.dto.UpdateLoanLimitRequest;
import com.lendingplatform.customer.dto.UpdateStatusRequest;
import java.util.List;
import java.util.UUID;

public interface CustomerService {

    CustomerResponse create(CustomerRequest request);

    CustomerResponse getById(UUID id);

    List<CustomerResponse> list();

    CustomerResponse updateStatus(UUID id, UpdateStatusRequest request);

    CustomerResponse updateLoanLimit(UUID id, UpdateLoanLimitRequest request);

    CreditProfileResponse getCreditProfile(UUID customerId);
}
