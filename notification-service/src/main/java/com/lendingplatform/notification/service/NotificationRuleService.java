package com.lendingplatform.notification.service;

import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationRuleService {

    NotificationRuleResponse create(NotificationRuleRequest request);

    Page<NotificationRuleResponse> list(Pageable pageable);

    void disable(UUID id);
}
