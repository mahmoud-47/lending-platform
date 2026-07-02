package com.lendingplatform.loan.service;

import com.lendingplatform.loan.dto.DisburseLoanRequest;
import com.lendingplatform.loan.dto.LoanResponse;
import com.lendingplatform.loan.dto.RepaymentRequest;
import java.util.List;
import java.util.UUID;

public interface LoanService {

    LoanResponse disburse(DisburseLoanRequest request);

    LoanResponse getById(UUID id);

    List<LoanResponse> listByCustomer(UUID customerId);

    LoanResponse recordRepayment(UUID loanId, RepaymentRequest request);

    LoanResponse cancel(UUID loanId);
}
