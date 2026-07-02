package com.lendingplatform.notification.service;

import com.lendingplatform.notification.messaging.LoanEventMessage;

public interface NotificationService {

    void processEvent(LoanEventMessage event);
}
