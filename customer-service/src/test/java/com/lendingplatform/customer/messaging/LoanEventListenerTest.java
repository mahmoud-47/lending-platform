package com.lendingplatform.customer.messaging;

import static org.mockito.Mockito.verify;

import com.lendingplatform.customer.service.CreditProfileEventHandler;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LoanEventListenerTest {

    @Mock
    private CreditProfileEventHandler creditProfileEventHandler;

    private LoanEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new LoanEventListener(creditProfileEventHandler);
    }

    @Test
    void onLoanEvent_delegatesToEventHandler() {
        LoanEventMessage event = new LoanEventMessage(
                LoanEventType.LOAN_CREATED, UUID.randomUUID(), "LN-1", UUID.randomUUID(), "Amara",
                "a@example.com", "+221700000000", UUID.randomUUID(), "QuickLoan30D",
                BigDecimal.valueOf(1000), BigDecimal.valueOf(1000), null, LocalDate.now(), Instant.now());

        listener.onLoanEvent(event);

        verify(creditProfileEventHandler).handle(event);
    }
}
