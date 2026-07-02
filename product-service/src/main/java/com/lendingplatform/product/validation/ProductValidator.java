package com.lendingplatform.product.validation;

import com.lendingplatform.product.domain.ChargeMode;
import com.lendingplatform.product.domain.FeeType;
import com.lendingplatform.product.domain.RepaymentStructure;
import com.lendingplatform.product.domain.TenureStructure;
import com.lendingplatform.product.dto.LoanProductRequest;
import com.lendingplatform.product.dto.ProductFeeRequest;
import com.lendingplatform.product.exception.BusinessRuleException;
import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Cross-field validation that plain Bean Validation annotations cannot express: which fields
 * are required depends on the value of other fields (tenure structure, repayment structure,
 * fee charge mode).
 */
@Component
public class ProductValidator {

    public void validate(LoanProductRequest request) {
        validateAmountRange(request);
        validateTenure(request);
        validateRepaymentStructure(request);
        validateFees(request.fees());
    }

    private void validateAmountRange(LoanProductRequest request) {
        if (request.minAmount().compareTo(request.maxAmount()) > 0) {
            throw new BusinessRuleException("minAmount must not be greater than maxAmount");
        }
    }

    private void validateTenure(LoanProductRequest request) {
        if (request.tenureStructure() == TenureStructure.FIXED) {
            if (request.tenureValue() == null || request.tenureValue() <= 0) {
                throw new BusinessRuleException("tenureValue is required and must be positive for FIXED tenure");
            }
        } else {
            if (request.minTenure() == null || request.maxTenure() == null) {
                throw new BusinessRuleException("minTenure and maxTenure are required for FLEXIBLE tenure");
            }
            if (request.minTenure() <= 0 || request.maxTenure() <= 0) {
                throw new BusinessRuleException("minTenure and maxTenure must be positive");
            }
            if (request.minTenure() > request.maxTenure()) {
                throw new BusinessRuleException("minTenure must not be greater than maxTenure");
            }
        }
    }

    private void validateRepaymentStructure(LoanProductRequest request) {
        if (request.repaymentStructure() == RepaymentStructure.INSTALLMENT) {
            if (request.installmentCount() == null || request.installmentCount() < 2) {
                throw new BusinessRuleException("installmentCount must be at least 2 for INSTALLMENT products");
            }
            if (request.tenureStructure() == TenureStructure.FIXED
                    && request.tenureValue() < request.installmentCount()) {
                throw new BusinessRuleException("tenureValue must be greater than or equal to installmentCount");
            }
        }
    }

    private void validateFees(java.util.List<ProductFeeRequest> fees) {
        Set<FeeType> seen = EnumSet.noneOf(FeeType.class);
        for (ProductFeeRequest fee : fees) {
            if (!seen.add(fee.feeType())) {
                throw new BusinessRuleException("duplicate fee type configured: " + fee.feeType());
            }
            validateChargeMode(fee);
            validateGracePeriod(fee);
        }
    }

    private void validateChargeMode(ProductFeeRequest fee) {
        if (fee.chargeMode() == ChargeMode.FLAT) {
            if (!isPositive(fee.amount())) {
                throw new BusinessRuleException(fee.feeType() + ": amount is required and must be positive for FLAT fees");
            }
            if (fee.rate() != null) {
                throw new BusinessRuleException(fee.feeType() + ": rate must not be set for FLAT fees");
            }
        } else {
            if (!isPositive(fee.rate())) {
                throw new BusinessRuleException(fee.feeType() + ": rate is required and must be positive for PERCENTAGE fees");
            }
            if (fee.amount() != null) {
                throw new BusinessRuleException(fee.feeType() + ": amount must not be set for PERCENTAGE fees");
            }
        }
    }

    private void validateGracePeriod(ProductFeeRequest fee) {
        if (fee.feeType() == FeeType.LATE_FEE) {
            if (fee.daysAfterDue() == null || fee.daysAfterDue() < 0) {
                throw new BusinessRuleException("daysAfterDue is required and must not be negative for LATE_FEE");
            }
        } else if (fee.daysAfterDue() != null) {
            throw new BusinessRuleException(fee.feeType() + ": daysAfterDue only applies to LATE_FEE");
        }
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }
}
