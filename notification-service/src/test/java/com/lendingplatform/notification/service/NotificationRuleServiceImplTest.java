package com.lendingplatform.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationRule;
import com.lendingplatform.notification.domain.RiskBand;
import com.lendingplatform.notification.dto.NotificationRuleRequest;
import com.lendingplatform.notification.dto.NotificationRuleResponse;
import com.lendingplatform.notification.exception.ResourceNotFoundException;
import com.lendingplatform.notification.mapper.NotificationMapper;
import com.lendingplatform.notification.repository.NotificationRuleRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class NotificationRuleServiceImplTest {

    @Mock
    private NotificationRuleRepository notificationRuleRepository;

    @Mock
    private NotificationMapper notificationMapper;

    private NotificationRuleServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationRuleServiceImpl(notificationRuleRepository, notificationMapper);
    }

    @Test
    void createsAndSavesRule() {
        UUID productId = UUID.randomUUID();
        NotificationRuleRequest request = new NotificationRuleRequest(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, productId, null);
        NotificationRule saved = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, productId);
        NotificationRuleResponse response = new NotificationRuleResponse(
                saved.getId(), NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, true, 0, 3, productId, null);

        when(notificationRuleRepository.save(any(NotificationRule.class))).thenReturn(saved);
        when(notificationMapper.toResponse(saved)).thenReturn(response);

        NotificationRuleResponse result = service.create(request);

        ArgumentCaptor<NotificationRule> captor = ArgumentCaptor.forClass(NotificationRule.class);
        verify(notificationRuleRepository).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo(NotificationEventType.LOAN_CREATED);
        assertThat(captor.getValue().getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(captor.getValue().getProductId()).isEqualTo(productId);
        assertThat(result).isEqualTo(response);
    }

    @Test
    void createsAndSavesRuleWithRiskBand() {
        NotificationRuleRequest request = new NotificationRuleRequest(
                NotificationEventType.LOAN_OVERDUE, NotificationChannel.PUSH, null, RiskBand.HIGH);
        NotificationRule saved = new NotificationRule(
                NotificationEventType.LOAN_OVERDUE, NotificationChannel.PUSH, null, RiskBand.HIGH);
        NotificationRuleResponse response = new NotificationRuleResponse(
                saved.getId(), NotificationEventType.LOAN_OVERDUE, NotificationChannel.PUSH, true, 0, 3, null, RiskBand.HIGH);

        when(notificationRuleRepository.save(any(NotificationRule.class))).thenReturn(saved);
        when(notificationMapper.toResponse(saved)).thenReturn(response);

        NotificationRuleResponse result = service.create(request);

        ArgumentCaptor<NotificationRule> captor = ArgumentCaptor.forClass(NotificationRule.class);
        verify(notificationRuleRepository).save(captor.capture());
        assertThat(captor.getValue().getRiskBand()).isEqualTo(RiskBand.HIGH);
        assertThat(result.riskBand()).isEqualTo(RiskBand.HIGH);
    }

    @Test
    void listsAllRulesMappedToResponses() {
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_OVERDUE, NotificationChannel.SMS, null);
        NotificationRuleResponse response = new NotificationRuleResponse(
                rule.getId(), NotificationEventType.LOAN_OVERDUE, NotificationChannel.SMS, true, 0, 3, null, null);
        Pageable pageable = PageRequest.of(0, 20);

        when(notificationRuleRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(rule)));
        when(notificationMapper.toResponse(rule)).thenReturn(response);

        Page<NotificationRuleResponse> result = service.list(pageable);

        assertThat(result.getContent()).containsExactly(response);
    }

    @Test
    void listReturnsEmptyWhenNoRules() {
        Pageable pageable = PageRequest.of(0, 20);
        when(notificationRuleRepository.findAll(pageable)).thenReturn(Page.empty());

        assertThat(service.list(pageable)).isEmpty();
    }

    @Test
    void disablesExistingRule() {
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        UUID id = rule.getId();

        when(notificationRuleRepository.findById(id)).thenReturn(Optional.of(rule));

        service.disable(id);

        assertThat(rule.isEnabled()).isFalse();
    }

    @Test
    void disableThrowsWhenRuleNotFound() {
        UUID id = UUID.randomUUID();
        when(notificationRuleRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.disable(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }
}
