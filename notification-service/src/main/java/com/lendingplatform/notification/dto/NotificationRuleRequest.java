package com.lendingplatform.notification.dto;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record NotificationRuleRequest(
        @NotNull NotificationEventType eventType, @NotNull NotificationChannel channel, UUID productId) {
}
