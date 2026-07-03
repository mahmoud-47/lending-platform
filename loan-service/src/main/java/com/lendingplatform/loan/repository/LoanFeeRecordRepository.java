package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.FeeType;
import com.lendingplatform.loan.domain.LoanFeeRecord;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanFeeRecordRepository extends JpaRepository<LoanFeeRecord, UUID> {

    boolean existsByLoanIdAndFeeTypeAndChargedFor(UUID loanId, FeeType feeType, LocalDate chargedFor);

    boolean existsByLoanIdAndFeeType(UUID loanId, FeeType feeType);

    @Query("SELECT COALESCE(SUM(r.amount), 0) FROM LoanFeeRecord r WHERE r.loanId = :loanId AND r.feeType = :feeType")
    BigDecimal sumAmountByLoanIdAndFeeType(@Param("loanId") UUID loanId, @Param("feeType") FeeType feeType);
}
