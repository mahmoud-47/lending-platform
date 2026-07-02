package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.LoanFeeRecord;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanFeeRecordRepository extends JpaRepository<LoanFeeRecord, UUID> {

    boolean existsByLoanIdAndFeeTypeAndChargedFor(UUID loanId, FeeType feeType, LocalDate chargedFor);
}
