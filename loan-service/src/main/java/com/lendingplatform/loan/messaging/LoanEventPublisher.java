package com.lendingplatform.loan.messaging;

import com.lendingplatform.loan.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
public class LoanEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public LoanEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(LoanEventMessage event) {
        String routingKey = "loan.event." + event.eventType().name().toLowerCase();
        rabbitTemplate.convertAndSend(RabbitMQConfig.LOAN_EVENTS_EXCHANGE, routingKey, event);
    }
}
