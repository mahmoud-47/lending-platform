package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.Repayment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RepaymentRepository extends JpaRepository<Repayment, UUID> {

    boolean existsByReference(String reference);

    boolean existsByLoanId(UUID loanId);
}
