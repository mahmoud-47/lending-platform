package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, UUID> {

    Optional<Loan> findByLoanRef(String loanRef);

    List<Loan> findByCustomerId(UUID customerId);

    List<Loan> findByStatusAndDueDateBefore(LoanStatus status, LocalDate date);

    List<Loan> findByStatusAndDueDate(LoanStatus status, LocalDate date);

    List<Loan> findByStatus(LoanStatus status);

    List<Loan> findByStatusAndOverdueAtBefore(LoanStatus status, Instant cutoff);

    long countByStatus(LoanStatus status);
}
