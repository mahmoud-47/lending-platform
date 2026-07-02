package com.lendingplatform.notification.dto;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationStatus;
import java.time.Instant;
import java.util.UUID;

public record NotificationLogResponse(
        UUID id,
        UUID loanId,
        UUID customerId,
        NotificationEventType eventType,
        NotificationChannel channel,
        String recipient,
        String subject,
        NotificationStatus status,
        String failureReason,
        Instant sentAt,
        int attemptCount) {
}
