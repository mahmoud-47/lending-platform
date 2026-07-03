package com.lendingplatform.notification.messaging;

import static org.mockito.Mockito.verify;

import com.lendingplatform.notification.domain.RiskBand;
import com.lendingplatform.notification.service.NotificationService;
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
    private NotificationService notificationService;

    private LoanEventListener listener;

    @BeforeEach
    void setUp() {
        listener = new LoanEventListener(notificationService);
    }

    @Test
    void onLoanEventDelegatesToNotificationService() {
        LoanEventMessage event = new LoanEventMessage(
                LoanEventType.LOAN_CREATED, UUID.randomUUID(), "LN-1", UUID.randomUUID(), "Amara",
                "amara@example.com", "+221700000000", UUID.randomUUID(), "QuickLoan30D",
                BigDecimal.valueOf(2000), BigDecimal.valueOf(2050), null, LocalDate.now().plusDays(30), Instant.now(),
                RiskBand.LOW);

        listener.onLoanEvent(event);

        verify(notificationService).processEvent(event);
    }
}
