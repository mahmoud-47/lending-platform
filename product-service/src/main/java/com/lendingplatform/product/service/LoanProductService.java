package com.lendingplatform.product.service;

import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.LoanProductResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface LoanProductService {

    LoanProductResponse create(LoanProductRequest request);

    LoanProductResponse getById(UUID id);

    Page<LoanProductResponse> list(boolean activeOnly, Pageable pageable);

    LoanProductResponse update(UUID id, LoanProductRequest request);

    void deactivate(UUID id);
}
