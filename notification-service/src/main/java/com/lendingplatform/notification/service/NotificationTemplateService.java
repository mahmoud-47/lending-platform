package com.lendingplatform.notification.service;

import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationTemplateService {

    NotificationTemplateResponse create(NotificationTemplateRequest request);

    Page<NotificationTemplateResponse> list(Pageable pageable);

    void deactivate(UUID id);
}
