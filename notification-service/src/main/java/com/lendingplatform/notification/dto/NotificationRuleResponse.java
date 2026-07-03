package com.lendingplatform.notification.dto;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.RiskBand;
import java.util.UUID;

public record NotificationRuleResponse(
        UUID id,
        NotificationEventType eventType,
        NotificationChannel channel,
        boolean enabled,
        int delayMinutes,
        int retryCount,
        UUID productId,
        RiskBand riskBand) {
}
