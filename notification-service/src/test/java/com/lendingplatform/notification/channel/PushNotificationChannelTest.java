package com.lendingplatform.notification.channel;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThat;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PushNotificationChannelTest {

    private final PushNotificationChannel channel = new PushNotificationChannel();

    @Test
    void getChannelReturnsPush() {
        assertThat(channel.getChannel()).isEqualTo(NotificationChannel.PUSH);
    }

    @Test
    void dispatchLogsAndDoesNotThrow() {
        NotificationLog log = new NotificationLog(
                UUID.randomUUID(), UUID.randomUUID(), NotificationEventType.LOAN_OVERDUE, NotificationChannel.PUSH,
                "device-token", null, "Your loan is overdue.");

        assertThatCode(() -> channel.dispatch(log)).doesNotThrowAnyException();
    }
}
