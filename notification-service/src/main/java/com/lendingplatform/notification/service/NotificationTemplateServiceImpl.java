package com.lendingplatform.notification.service;

import com.lendingplatform.notification.domain.NotificationTemplate;
import com.lendingplatform.notification.dto.NotificationTemplateRequest;
import com.lendingplatform.notification.dto.NotificationTemplateResponse;
import com.lendingplatform.notification.exception.ResourceNotFoundException;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationTemplateRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationTemplateServiceImpl implements NotificationTemplateService {

    private final NotificationTemplateRepository notificationTemplateRepository;
    private final NotificationMapper notificationMapper;

    public NotificationTemplateServiceImpl(
            NotificationTemplateRepository notificationTemplateRepository, NotificationMapper notificationMapper) {
        this.notificationTemplateRepository = notificationTemplateRepository;
        this.notificationMapper = notificationMapper;
    }

    @Override
    @Transactional
    public NotificationTemplateResponse create(NotificationTemplateRequest request) {
        NotificationTemplate template = new NotificationTemplate(
                request.eventType(), request.channel(), request.subject(), request.bodyTemplate());
        return notificationMapper.toResponse(notificationTemplateRepository.save(template));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationTemplateResponse> list(Pageable pageable) {
        return notificationTemplateRepository.findAll(pageable).map(notificationMapper::toResponse);
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        NotificationTemplate template = notificationTemplateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("notification template " + id + " not found"));
        template.setActive(false);
    }
}
