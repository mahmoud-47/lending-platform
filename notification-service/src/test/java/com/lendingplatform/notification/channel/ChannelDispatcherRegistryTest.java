package com.lendingplatform.notification.channel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.domain.NotificationChannel;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChannelDispatcherRegistryTest {

    @Mock
    private NotificationChannelDispatcher emailDispatcher;

    @Mock
    private NotificationChannelDispatcher smsDispatcher;

    @Test
    void resolvesRegisteredDispatcherByChannel() {
        when(emailDispatcher.getChannel()).thenReturn(NotificationChannel.EMAIL);
        when(smsDispatcher.getChannel()).thenReturn(NotificationChannel.SMS);

        ChannelDispatcherRegistry registry = new ChannelDispatcherRegistry(List.of(emailDispatcher, smsDispatcher));

        assertThat(registry.get(NotificationChannel.EMAIL)).isSameAs(emailDispatcher);
        assertThat(registry.get(NotificationChannel.SMS)).isSameAs(smsDispatcher);
    }

    @Test
    void throwsWhenNoDispatcherRegisteredForChannel() {
        when(emailDispatcher.getChannel()).thenReturn(NotificationChannel.EMAIL);

        ChannelDispatcherRegistry registry = new ChannelDispatcherRegistry(List.of(emailDispatcher));

        assertThatThrownBy(() -> registry.get(NotificationChannel.PUSH))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PUSH");
    }
}
