package com.lendingplatform.product.repository;

import com.lendingplatform.product.domain.LoanProduct;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanProductRepository extends JpaRepository<LoanProduct, UUID> {

    Page<LoanProduct> findByActiveTrue(Pageable pageable);

    boolean existsByName(String name);
}
