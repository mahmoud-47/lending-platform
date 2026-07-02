package com.lendingplatform.notification.channel;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThat;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SmsNotificationChannelTest {

    private final SmsNotificationChannel channel = new SmsNotificationChannel();

    @Test
    void getChannelReturnsSms() {
        assertThat(channel.getChannel()).isEqualTo(NotificationChannel.SMS);
    }

    @Test
    void dispatchLogsAndDoesNotThrow() {
        NotificationLog log = new NotificationLog(
                UUID.randomUUID(), UUID.randomUUID(), NotificationEventType.PAYMENT_DUE, NotificationChannel.SMS,
                "+221700000000", null, "Your payment is due.");

        assertThatCode(() -> channel.dispatch(log)).doesNotThrowAnyException();
    }
}
