package com.lendingplatform.customer.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.customer.domain.CreditProfile;
import com.lendingplatform.customer.messaging.LoanEventMessage;
import com.lendingplatform.customer.messaging.LoanEventType;
import com.lendingplatform.customer.repository.CreditProfileRepository;
import com.lendingplatform.customer.repository.ProcessedEventRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreditProfileEventHandlerTest {

    @Mock
    private CreditProfileRepository creditProfileRepository;

    @Mock
    private ProcessedEventRepository processedEventRepository;

    private CreditProfileEventHandler handler;

    @BeforeEach
    void setUp() {
        handler = new CreditProfileEventHandler(creditProfileRepository, processedEventRepository);
    }

    private LoanEventMessage event(LoanEventType type, UUID customerId, BigDecimal outstandingBalance, BigDecimal repaymentAmount) {
        return new LoanEventMessage(
                type, UUID.randomUUID(), "LN-1", customerId, "Amara", "a@example.com", "+221700000000",
                UUID.randomUUID(), "QuickLoan30D", BigDecimal.valueOf(1000), outstandingBalance, repaymentAmount,
                LocalDate.now(), Instant.now());
    }

    @Test
    void skipsAlreadyProcessedEvent() {
        UUID customerId = UUID.randomUUID();
        LoanEventMessage event = event(LoanEventType.LOAN_CREATED, customerId, null, null);
        when(processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(
                event.loanId(), event.eventType(), event.eventTimestamp())).thenReturn(true);

        handler.handle(event);

        verify(creditProfileRepository, never()).findByCustomerId(any());
    }

    @Test
    void ignoresEventWhenCustomerHasNoCreditProfile() {
        UUID customerId = UUID.randomUUID();
        LoanEventMessage event = event(LoanEventType.LOAN_CREATED, customerId, null, null);
        when(processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(any(), any(), any())).thenReturn(false);
        when(creditProfileRepository.findByCustomerId(customerId)).thenReturn(Optional.empty());

        handler.handle(event);

        verify(creditProfileRepository, never()).save(any());
    }

    @Test
    void loanCreatedIncrementsCounts() {
        UUID customerId = UUID.randomUUID();
        CreditProfile profile = new CreditProfile(customerId);
        LoanEventMessage event = event(LoanEventType.LOAN_CREATED, customerId, null, null);
        when(processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(any(), any(), any())).thenReturn(false);
        when(creditProfileRepository.findByCustomerId(customerId)).thenReturn(Optional.of(profile));

        handler.handle(event);

        org.assertj.core.api.Assertions.assertThat(profile.getTotalLoansCount()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(profile.getActiveLoansCount()).isEqualTo(1);
        verify(creditProfileRepository).save(profile);
        verify(processedEventRepository, times(1)).save(any());
    }

    @Test
    void repaymentReceivedWithZeroBalanceClosesLoan() {
        UUID customerId = UUID.randomUUID();
        CreditProfile profile = new CreditProfile(customerId);
        profile.registerNewLoan();
        LoanEventMessage event = event(LoanEventType.REPAYMENT_RECEIVED, customerId, BigDecimal.ZERO, BigDecimal.valueOf(1000));
        when(processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(any(), any(), any())).thenReturn(false);
        when(creditProfileRepository.findByCustomerId(customerId)).thenReturn(Optional.of(profile));

        handler.handle(event);

        org.assertj.core.api.Assertions.assertThat(profile.getActiveLoansCount()).isEqualTo(0);
        org.assertj.core.api.Assertions.assertThat(profile.getTotalRepaidAmount()).isEqualByComparingTo("1000");
    }

    @Test
    void loanWrittenOffIncrementsDefaultCount() {
        UUID customerId = UUID.randomUUID();
        CreditProfile profile = new CreditProfile(customerId);
        profile.registerNewLoan();
        LoanEventMessage event = event(LoanEventType.LOAN_WRITTEN_OFF, customerId, null, null);
        when(processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(any(), any(), any())).thenReturn(false);
        when(creditProfileRepository.findByCustomerId(customerId)).thenReturn(Optional.of(profile));

        handler.handle(event);

        org.assertj.core.api.Assertions.assertThat(profile.getDefaultCount()).isEqualTo(1);
    }

    @Test
    void overdueAndPaymentDueEventsAreNoOps() {
        UUID customerId = UUID.randomUUID();
        CreditProfile profile = new CreditProfile(customerId);
        LoanEventMessage event = event(LoanEventType.LOAN_OVERDUE, customerId, null, null);
        when(processedEventRepository.existsByLoanIdAndEventTypeAndEventTimestamp(any(), any(), any())).thenReturn(false);
        when(creditProfileRepository.findByCustomerId(customerId)).thenReturn(Optional.of(profile));

        handler.handle(event);

        org.assertj.core.api.Assertions.assertThat(profile.getTotalLoansCount()).isZero();
        verify(creditProfileRepository).save(profile);
    }
}
