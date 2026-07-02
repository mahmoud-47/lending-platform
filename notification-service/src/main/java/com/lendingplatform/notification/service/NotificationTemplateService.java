package com.lendingplatform.notification.service;

import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import java.util.List;
import java.util.UUID;

public interface NotificationTemplateService {

    NotificationTemplateResponse create(NotificationTemplateRequest request);

    List<NotificationTemplateResponse> list();

    void deactivate(UUID id);
}
