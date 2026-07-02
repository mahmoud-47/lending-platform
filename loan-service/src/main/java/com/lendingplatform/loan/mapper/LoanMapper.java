package com.lendingplatform.loan.mapper;

import com.lendingplatform.loan.domain.Installment;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.dto.InstallmentResponse;
import com.lendingplatform.loan.dto.LoanResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LoanMapper {

    LoanResponse toResponse(Loan loan);

    InstallmentResponse toResponse(Installment installment);
}
