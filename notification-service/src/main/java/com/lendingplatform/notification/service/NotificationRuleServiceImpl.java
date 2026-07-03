package com.lendingplatform.notification.service;

import com.lendingplatform.notification.domain.NotificationRule;
import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.exception.ResourceNotFoundException;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationRuleRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationRuleServiceImpl implements NotificationRuleService {

    private final NotificationRuleRepository notificationRuleRepository;
    private final NotificationMapper notificationMapper;

    public NotificationRuleServiceImpl(NotificationRuleRepository notificationRuleRepository, NotificationMapper notificationMapper) {
        this.notificationRuleRepository = notificationRuleRepository;
        this.notificationMapper = notificationMapper;
    }

    @Override
    @Transactional
    public NotificationRuleResponse create(NotificationRuleRequest request) {
        NotificationRule rule = new NotificationRule(
                request.eventType(), request.channel(), request.productId(), request.riskBand());
        return notificationMapper.toResponse(notificationRuleRepository.save(rule));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationRuleResponse> list(Pageable pageable) {
        return notificationRuleRepository.findAll(pageable).map(notificationMapper::toResponse);
    }

    @Override
    @Transactional
    public void disable(UUID id) {
        NotificationRule rule = notificationRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("notification rule " + id + " not found"));
        rule.setEnabled(false);
    }
}
