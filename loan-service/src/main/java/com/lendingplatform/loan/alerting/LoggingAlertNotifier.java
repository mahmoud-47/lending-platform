package com.lendingplatform.loan.alerting;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Mocked implementation - logs the alert as structured JSON instead of paging anyone. See
 * ARCHITECTURE.md "Resilience & Reliability": a production deployment would pair this with an
 * external, independently-running heartbeat check instead of (or in addition to) this.
 */
@Component
public class LoggingAlertNotifier implements AlertNotifier {

    private static final Logger log = LoggerFactory.getLogger(LoggingAlertNotifier.class);

    @Override
    public void notify(String message) {
        log.error("ALERT: {}", message);
    }
}
