package com.lendingplatform.notification.channel;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Stub - logs intent instead of calling Firebase Cloud Messaging (or similar).
 */
@Component
public class PushNotificationChannel implements NotificationChannelDispatcher {

    private static final Logger log = LoggerFactory.getLogger(PushNotificationChannel.class);

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.PUSH;
    }

    @Override
    public void dispatch(NotificationLog notificationLog) {
        log.info("Push to {}: {}", notificationLog.getRecipient(), notificationLog.getBody());
    }
}
