package com.lendingplatform.loan.alerting;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Mocked implementation - logs the alert instead of paging anyone. A production deployment
 * would pair this with an external, independently-running heartbeat check instead of (or in
 * addition to) this, since a total loan-service outage would mean nothing here ever runs.
 */
@Component
public class LoggingAlertNotifier implements AlertNotifier {

    private static final Logger log = LoggerFactory.getLogger(LoggingAlertNotifier.class);

    @Override
    public void notify(String message) {
        log.error("ALERT: {}", message);
    }
}
