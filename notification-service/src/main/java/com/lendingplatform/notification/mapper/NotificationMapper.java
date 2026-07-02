package com.lendingplatform.notification.mapper;

import com.lendingplatform.notification.domain.NotificationLog;
import com.lendingplatform.notification.domain.NotificationRule;
import com.lendingplatform.notification.domain.NotificationTemplate;
import com.lendingplatform.notification.dto.NotificationLogResponse;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    NotificationTemplateResponse toResponse(NotificationTemplate template);

    NotificationRuleResponse toResponse(NotificationRule rule);

    NotificationLogResponse toResponse(NotificationLog log);
}
