package com.lendingplatform.notification.service;

import com.lendingplatform.notification.channel.ChannelDispatcherRegistry;
import com.lendingplatform.notification.domain.NotificationChannel;
import com.lendingplatform.notification.domain.NotificationEventType;
import com.lendingplatform.notification.domain.NotificationLog;
import com.lendingplatform.notification.domain.NotificationRule;
import com.lendingplatform.notification.domain.NotificationTemplate;
import com.lendingplatform.notification.messaging.LoanEventMessage;
import com.lendingplatform.notification.repository.NotificationLogRepository;
import com.lendingplatform.notification.repository.NotificationRuleRepository;
import com.lendingplatform.notification.repository.NotificationTemplateRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);
    private static final long RETRY_PAUSE_MILLIS = 200;

    private final NotificationRuleRepository notificationRuleRepository;
    private final NotificationTemplateRepository notificationTemplateRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final TemplateEngine templateEngine;
    private final TemplateVariableBuilder templateVariableBuilder;
    private final ChannelDispatcherRegistry channelDispatcherRegistry;
    private final TaskScheduler taskScheduler;

    public NotificationServiceImpl(
            NotificationRuleRepository notificationRuleRepository,
            NotificationTemplateRepository notificationTemplateRepository,
            NotificationLogRepository notificationLogRepository,
            TemplateEngine templateEngine,
            TemplateVariableBuilder templateVariableBuilder,
            ChannelDispatcherRegistry channelDispatcherRegistry,
            TaskScheduler taskScheduler) {
        this.notificationRuleRepository = notificationRuleRepository;
        this.notificationTemplateRepository = notificationTemplateRepository;
        this.notificationLogRepository = notificationLogRepository;
        this.templateEngine = templateEngine;
        this.templateVariableBuilder = templateVariableBuilder;
        this.channelDispatcherRegistry = channelDispatcherRegistry;
        this.taskScheduler = taskScheduler;
    }

    @Override
    public void processEvent(LoanEventMessage event) {
        NotificationEventType eventType = NotificationEventType.valueOf(event.eventType().name());
        List<NotificationRule> rules = notificationRuleRepository.findByEventTypeAndEnabledTrue(eventType);

        for (NotificationRule rule : rules) {
            if (rule.getProductId() != null && !rule.getProductId().equals(event.productId())) {
                continue;
            }
            if (rule.getRiskBand() != null && !rule.getRiskBand().equals(event.customerRiskBand())) {
                continue;
            }
            processRule(event, eventType, rule);
        }
    }

    private void processRule(LoanEventMessage event, NotificationEventType eventType, NotificationRule rule) {
        NotificationTemplate template = notificationTemplateRepository
                .findByEventTypeAndChannelAndActiveTrue(eventType, rule.getChannel())
                .orElse(null);
        if (template == null) {
            log.warn("No active template for {}/{}, skipping notification", eventType, rule.getChannel());
            return;
        }

        Map<String, String> variables = templateVariableBuilder.build(event);
        String subject = templateEngine.render(template.getSubject(), variables);
        String body = templateEngine.render(template.getBodyTemplate(), variables);
        String recipient = resolveRecipient(event, rule.getChannel());

        NotificationLog notificationLog =
                new NotificationLog(event.loanId(), event.customerId(), eventType, rule.getChannel(), recipient, subject, body);
        notificationLogRepository.save(notificationLog);

        NotificationChannel channel = rule.getChannel();
        int retryCount = rule.getRetryCount();
        if (rule.getDelayMinutes() <= 0) {
            dispatchNow(channel, notificationLog, retryCount);
        } else {
            taskScheduler.schedule(
                    () -> dispatchNow(channel, notificationLog, retryCount),
                    Instant.now().plus(rule.getDelayMinutes(), ChronoUnit.MINUTES));
        }
    }

    private void dispatchNow(NotificationChannel channel, NotificationLog notificationLog, int retryCount) {
        int totalAttempts = Math.max(retryCount, 1);
        Exception lastException = null;

        for (int attempt = 1; attempt <= totalAttempts; attempt++) {
            try {
                channelDispatcherRegistry.get(channel).dispatch(notificationLog);
                notificationLog.markSent();
                notificationLogRepository.save(notificationLog);
                return;
            } catch (Exception ex) {
                lastException = ex;
                if (attempt < totalAttempts) {
                    log.warn(
                            "Attempt {}/{} to dispatch {} notification failed for loan {}: {}",
                            attempt,
                            totalAttempts,
                            channel,
                            notificationLog.getLoanId(),
                            ex.getMessage(),
                            ex);
                    try {
                        Thread.sleep(RETRY_PAUSE_MILLIS);
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        String failureMessage = lastException != null ? lastException.getMessage() : "dispatch failed";
        log.error(
                "Failed to dispatch {} notification for loan {} after {} attempt(s): {}",
                channel,
                notificationLog.getLoanId(),
                totalAttempts,
                failureMessage,
                lastException);
        notificationLog.markFailed(failureMessage);
        notificationLogRepository.save(notificationLog);
    }

    private String resolveRecipient(LoanEventMessage event, NotificationChannel channel) {
        return channel == NotificationChannel.EMAIL ? event.customerEmail() : event.customerPhone();
    }
}
