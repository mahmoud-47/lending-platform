package com.lendingplatform.notification.dto;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import java.util.UUID;

public record NotificationTemplateResponse(
        UUID id,
        NotificationEventType eventType,
        NotificationChannel channel,
        String subject,
        String bodyTemplate,
        boolean active) {
}
