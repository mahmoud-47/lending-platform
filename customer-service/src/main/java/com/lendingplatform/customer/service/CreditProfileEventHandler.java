package com.lendingplatform.customer.service;

import com.lendingplatform.customer.domain.CreditProfile;
import com.lendingplatform.customer.domain.ProcessedEvent;
import com.lendingplatform.customer.messaging.LoanEventMessage;
import com.lendingplatform.customer.repository.CreditProfileRepository;
import com.lendingplatform.customer.repository.ProcessedEventRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applies loan lifecycle events to a customer's credit profile. Credit-profile updates ride
 * the same loan.events stream notification-service consumes, rather than a synchronous call
 * from loan-service, so a customer-service outage never blocks a disbursement or repayment.
 */
@Service
public class CreditProfileEventHandler {

    private static final Logger log = LoggerFactory.getLogger(CreditProfileEventHandler.class);

    private final CreditProfileRepository creditProfileRepository;
    private final ProcessedEventRepository processedEventRepository;

    public CreditProfileEventHandler(
            CreditProfileRepository creditProfileRepository, ProcessedEventRepository processedEventRepository) {
        this.creditProfileRepository = creditProfileRepository;
        this.processedEventRepository = processedEventRepository;
    }

    @Transactional
    public void handle(LoanEventMessage event) {
        boolean alreadyProcessed = processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(
                event.loanId(), event.eventType(), event.eventTimestamp());
        if (alreadyProcessed) {
            log.info("Skipping already-processed event {} for loan {}", event.eventType(), event.loanId());
            return;
        }

        CreditProfile profile = creditProfileRepository.findByCustomerId(event.customerId()).orElse(null);
        if (profile == null) {
            log.warn("No credit profile found for customer {}, ignoring event {}", event.customerId(), event.eventType());
            return;
        }

        switch (event.eventType()) {
            case LOAN_CREATED -> profile.registerNewLoan();
            case REPAYMENT_RECEIVED -> {
                BigDecimal amount = event.repaymentAmount() != null ? event.repaymentAmount() : BigDecimal.ZERO;
                boolean loanClosed = event.outstandingBalance() != null
                        && event.outstandingBalance().compareTo(BigDecimal.ZERO) <= 0;
                profile.registerRepayment(amount, loanClosed);
            }
            case LOAN_WRITTEN_OFF -> profile.registerWriteOff();
            case LOAN_OVERDUE, PAYMENT_DUE -> {
                // No credit-profile impact: the scoring formula only looks at defaults and
                // active loan count, neither of which changes on these events.
            }
        }

        creditProfileRepository.save(profile);
        processedEventRepository.save(new ProcessedEvent(event.loanId(), event.eventType(), event.eventTimestamp()));
    }
}
