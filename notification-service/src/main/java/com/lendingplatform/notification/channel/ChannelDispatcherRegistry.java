package com.lendingplatform.notification.channel;

import com.lendingplatform.notification.domain.NotificationChannel;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class ChannelDispatcherRegistry {

    private final Map<NotificationChannel, NotificationChannelDispatcher> dispatchers;

    public ChannelDispatcherRegistry(List<NotificationChannelDispatcher> dispatchers) {
        this.dispatchers = dispatchers.stream()
                .collect(Collectors.toMap(NotificationChannelDispatcher::getChannel, Function.identity()));
    }

    public NotificationChannelDispatcher get(NotificationChannel channel) {
        NotificationChannelDispatcher dispatcher = dispatchers.get(channel);
        if (dispatcher == null) {
            throw new IllegalStateException("no dispatcher registered for channel " + channel);
        }
        return dispatcher;
    }
}
