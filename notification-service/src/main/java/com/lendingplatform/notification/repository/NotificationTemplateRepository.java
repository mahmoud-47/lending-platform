package com.lendingplatform.notification.repository;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationTemplate;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, UUID> {

    Optional<NotificationTemplate> findByEventTypeAndChannelAndActiveTrue(
            NotificationEventType eventType, NotificationChannel channel);
}
