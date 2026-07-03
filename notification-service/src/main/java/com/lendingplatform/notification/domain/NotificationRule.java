package com.lendingplatform.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notification_rules")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NotificationRule {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private NotificationEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationChannel channel;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "delay_minutes", nullable = false)
    private int delayMinutes = 0;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 3;

    @Column(name = "product_id")
    private UUID productId;

    // Null means "matches any risk band". See NotificationServiceImpl.processEvent - this lets
    // a rule target e.g. only HIGH-risk customers for a more assertive channel/cadence.
    @Enumerated(EnumType.STRING)
    @Column(name = "risk_band")
    private RiskBand riskBand;

    public NotificationRule(NotificationEventType eventType, NotificationChannel channel, UUID productId) {
        this.id = UUID.randomUUID();
        this.eventType = eventType;
        this.channel = channel;
        this.productId = productId;
    }

    public NotificationRule(
            NotificationEventType eventType, NotificationChannel channel, UUID productId, RiskBand riskBand) {
        this(eventType, channel, productId);
        this.riskBand = riskBand;
    }
}
