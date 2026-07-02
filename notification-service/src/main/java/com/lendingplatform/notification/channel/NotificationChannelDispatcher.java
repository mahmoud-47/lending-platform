package com.lendingplatform.notification.channel;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationLog;

public interface NotificationChannelDispatcher {

    NotificationChannel getChannel();

    /**
     * Sends the notification. Implementations throw on failure rather than swallowing it, so
     * the caller can record the failure reason on the log.
     */
    void dispatch(NotificationLog log) throws Exception;
}
