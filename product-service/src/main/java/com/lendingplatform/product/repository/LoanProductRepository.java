package com.lendingplatform.product.repository;

import com.lendingplatform.product.domain.LoanProduct;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanProductRepository extends JpaRepository<LoanProduct, UUID> {

    List<LoanProduct> findByActiveTrue();

    boolean existsByName(String name);
}
