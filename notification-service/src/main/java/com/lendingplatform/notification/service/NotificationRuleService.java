package com.lendingplatform.notification.service;

import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import java.util.List;
import java.util.UUID;

public interface NotificationRuleService {

    NotificationRuleResponse create(NotificationRuleRequest request);

    List<NotificationRuleResponse> list();

    void disable(UUID id);
}
