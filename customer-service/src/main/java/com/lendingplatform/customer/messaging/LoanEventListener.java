package com.lendingplatform.customer.messaging;

import com.lendingplatform.customer.config.RabbitMQConfig;
import com.lendingplatform.customer.service.CreditProfileEventHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LoanEventListener {

    private final CreditProfileEventHandler creditProfileEventHandler;

    public LoanEventListener(CreditProfileEventHandler creditProfileEventHandler) {
        this.creditProfileEventHandler = creditProfileEventHandler;
    }

    @RabbitListener(queues = RabbitMQConfig.CREDIT_EVENTS_QUEUE, containerFactory = "rabbitListenerContainerFactory")
    public void onLoanEvent(LoanEventMessage event) {
        creditProfileEventHandler.handle(event);
    }
}
