package com.lendingplatform.loan.domain;

/**
 * Mirrors product-service's ServiceFeeTiming enum by name so Jackson can deserialize the JSON
 * string produced across the Feign client boundary. There is no shared library between services -
 * see LoanEventMessage.customerRiskBand for the existing precedent of this pattern in this module.
 */
public enum ServiceFeeTiming {
    AT_DISBURSEMENT,
    POST_DISBURSEMENT
}
