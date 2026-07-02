package com.lendingplatform.notification.channel;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stub - logs intent instead of calling a real SMS provider. Ready to be swapped for a Twilio
 * (or similar) implementation without touching NotificationServiceImpl.
 */
@Component
public class SmsNotificationChannel implements NotificationChannelDispatcher {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationChannel.class);

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.SMS;
    }

    @Override
    public void dispatch(NotificationLog notificationLog) {
        log.info("SMS to {}: {}", notificationLog.getRecipient(), notificationLog.getBody());
    }
}
