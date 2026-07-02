package com.lendingplatform.product.service;

import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import java.util.List;
import java.util.UUID;

public interface LoanProductService {

    LoanProductResponse create(LoanProductRequest request);

    LoanProductResponse getById(UUID id);

    List<LoanProductResponse> list(boolean activeOnly);

    LoanProductResponse update(UUID id, LoanProductRequest request);

    void deactivate(UUID id);
}
