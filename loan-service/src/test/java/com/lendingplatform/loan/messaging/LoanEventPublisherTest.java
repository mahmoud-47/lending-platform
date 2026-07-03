package com.lendingplatform.loan.messaging;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.lendingplatform.loan.config.RabbitMQConfig;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class LoanEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    private LoanEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new LoanEventPublisher(rabbitTemplate);
    }

    private LoanEventMessage eventOfType(LoanEventType type) {
        return new LoanEventMessage(
                type, UUID.randomUUID(), "LN-1", UUID.randomUUID(), "Amara Diallo",
                "amara@example.com", "+221700000000", UUID.randomUUID(), "QuickLoan30D",
                BigDecimal.valueOf(2000), BigDecimal.valueOf(2050), null,
                LocalDate.now().plusDays(30), Instant.now(), "LOW");
    }

    @Test
    void publish_sendsToLoanEventsExchangeWithLowerCaseRoutingKey_loanCreated() {
        LoanEventMessage event = eventOfType(LoanEventType.LOAN_CREATED);

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.LOAN_EVENTS_EXCHANGE), eq("loan.event.loan_created"), eq(event));
    }

    @Test
    void publish_sendsToLoanEventsExchangeWithLowerCaseRoutingKey_repaymentReceived() {
        LoanEventMessage event = eventOfType(LoanEventType.REPAYMENT_RECEIVED);

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.LOAN_EVENTS_EXCHANGE), eq("loan.event.repayment_received"), eq(event));
    }

    @Test
    void publish_sendsToLoanEventsExchangeWithLowerCaseRoutingKey_loanWrittenOff() {
        LoanEventMessage event = eventOfType(LoanEventType.LOAN_WRITTEN_OFF);

        publisher.publish(event);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.LOAN_EVENTS_EXCHANGE), eq("loan.event.loan_written_off"), eq(event));
    }
}
