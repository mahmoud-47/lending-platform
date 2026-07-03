package com.lendingplatform.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.notification.channel.ChannelDispatcherRegistry;
import com.lendingplatform.notification.channel.NotificationChannelDispatcher;
import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import com.lendingplatform.notification.domain.NotificationRule;
import com.lendingplatform.notification.domain.NotificationStatus;
import com.lendingplatform.notification.domain.NotificationTemplate;
import com.lendingplatform.notification.domain.RiskBand;
import com.lendingplatform.notification.messaging.LoanEventMessage;
import com.lendingplatform.notification.messaging.LoanEventType;
import com.lendingplatform.notification.repository.NotificationLogRepository;
import com.lendingplatform.notification.repository.NotificationRuleRepository;
import com.lendingplatform.notification.repository.NotificationTemplateRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.TaskScheduler;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRuleRepository notificationRuleRepository;

    @Mock
    private NotificationTemplateRepository notificationTemplateRepository;

    @Mock
    private NotificationLogRepository notificationLogRepository;

    @Mock
    private ChannelDispatcherRegistry channelDispatcherRegistry;

    @Mock
    private NotificationChannelDispatcher dispatcher;

    @Mock
    private TaskScheduler taskScheduler;

    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new NotificationServiceImpl(
                notificationRuleRepository,
                notificationTemplateRepository,
                notificationLogRepository,
                new TemplateEngine(),
                new TemplateVariableBuilder(),
                channelDispatcherRegistry,
                taskScheduler);
    }

    private LoanEventMessage createdEvent(UUID productId) {
        return new LoanEventMessage(
                LoanEventType.LOAN_CREATED, UUID.randomUUID(), "LN-1", UUID.randomUUID(), "Amara",
                "amara@example.com", "+221700000000", productId, "QuickLoan30D",
                BigDecimal.valueOf(2000), BigDecimal.valueOf(2050), null, LocalDate.now().plusDays(30), Instant.now(),
                RiskBand.LOW);
    }

    @Test
    void sendsNotificationWhenRuleAndTemplateExist() {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);

        service.processEvent(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        NotificationLog savedLog = captor.getValue();
        assertThat(savedLog.getBody()).isEqualTo("Dear Amara, your loan LN-1 is ready.");
        assertThat(savedLog.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(savedLog.getRecipient()).isEqualTo("amara@example.com");
    }

    @Test
    void skipsRuleWhenProductDoesNotMatch() {
        UUID productId = UUID.randomUUID();
        UUID otherProductId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, otherProductId);

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));

        service.processEvent(event);

        verify(notificationTemplateRepository, never()).findByEventTypeAndChannelAndActiveTrue(any(), any());
    }

    @Test
    void skipsRuleWhenRiskBandDoesNotMatch() {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId); // customerRiskBand = LOW
        NotificationRule rule = new NotificationRule(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null, RiskBand.HIGH);

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));

        service.processEvent(event);

        verify(notificationTemplateRepository, never()).findByEventTypeAndChannelAndActiveTrue(any(), any());
    }

    @Test
    void sendsNotificationWhenRiskBandMatches() {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId); // customerRiskBand = LOW
        NotificationRule rule = new NotificationRule(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null, RiskBand.LOW);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);

        service.processEvent(event);

        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(any());
    }

    @Test
    void sendsNotificationWhenRuleHasNoRiskBandRestriction() {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId); // customerRiskBand = LOW
        // 3-arg constructor leaves riskBand null, meaning "matches any risk band".
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);

        service.processEvent(event);

        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(any());
    }

    @Test
    void skipsWhenNoActiveTemplateExists() {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.empty());

        service.processEvent(event);

        verify(notificationLogRepository, never()).save(any());
    }

    @Test
    void marksLogFailedWhenDispatchThrows() throws Exception {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created", "Hello {{customerName}}");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);
        doThrow(new RuntimeException("smtp down")).when(dispatcher).dispatch(any());

        service.processEvent(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(captor.getValue().getFailureReason()).isEqualTo("smtp down");
    }

    @Test
    void processRule_delayMinutesZero_dispatchesImmediately() throws Exception {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        rule.setDelayMinutes(0);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);

        service.processEvent(event);

        verify(dispatcher, times(1)).dispatch(any());
        verify(taskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void processRule_delayMinutesPositive_schedulesRatherThanDispatchingImmediately() throws Exception {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        rule.setDelayMinutes(5);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));

        service.processEvent(event);

        verify(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
        verify(dispatcher, never()).dispatch(any());
        verify(channelDispatcherRegistry, never()).get(any());
    }

    @Test
    void processRule_dispatchFailsThenSucceedsWithinRetryCount_marksSentAfterRetrying() throws Exception {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        rule.setRetryCount(2);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);
        doThrow(new RuntimeException("transient failure")).doNothing().when(dispatcher).dispatch(any());

        service.processEvent(event);

        verify(dispatcher, times(2)).dispatch(any());
        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void processRule_dispatchFailsForAllAttempts_marksFailedAfterExhaustingRetryCount() throws Exception {
        UUID productId = UUID.randomUUID();
        LoanEventMessage event = createdEvent(productId);
        NotificationRule rule = new NotificationRule(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, null);
        rule.setRetryCount(2);
        NotificationTemplate template = new NotificationTemplate(
                NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL, "Loan created",
                "Dear {{customerName}}, your loan {{loanRef}} is ready.");

        when(notificationRuleRepository.findByEventTypeAndEnabledTrue(NotificationEventType.LOAN_CREATED)).thenReturn(List.of(rule));
        when(notificationTemplateRepository.findByEventTypeAndChannelAndActiveTrue(NotificationEventType.LOAN_CREATED, NotificationChannel.EMAIL))
                .thenReturn(Optional.of(template));
        when(channelDispatcherRegistry.get(NotificationChannel.EMAIL)).thenReturn(dispatcher);
        doThrow(new RuntimeException("permanent failure")).when(dispatcher).dispatch(any());

        service.processEvent(event);

        verify(dispatcher, times(2)).dispatch(any());
        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(captor.getValue().getFailureReason()).isEqualTo("permanent failure");
    }
}
