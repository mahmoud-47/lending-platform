package com.lendingplatform.notification.dto;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NotificationTemplateRequest(
        @NotNull NotificationEventType eventType,
        @NotNull NotificationChannel channel,
        String subject,
        @NotBlank String bodyTemplate) {
}
