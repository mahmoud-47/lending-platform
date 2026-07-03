package com.lendingplatform.notification.dto;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.RiskBand;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * riskBand is optional - null means the rule matches customers of any risk band, matching
 * NotificationRule's own null-means-any-band semantics.
 */
public record NotificationRuleRequest(
        @NotNull NotificationEventType eventType, @NotNull NotificationChannel channel, UUID productId, RiskBand riskBand) {
}
