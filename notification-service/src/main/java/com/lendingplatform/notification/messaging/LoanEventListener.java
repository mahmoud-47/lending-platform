package com.lendingplatform.notification.messaging;

import com.lendingplatform.notification.config.RabbitMQConfig;
import com.lendingplatform.notification.service.NotificationService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LoanEventListener {

    private final NotificationService notificationService;

    public LoanEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = RabbitMQConfig.NOTIFICATIONS_QUEUE, containerFactory = "rabbitListenerContainerFactory")
    public void onLoanEvent(LoanEventMessage event) {
        notificationService.processEvent(event);
    }
}
