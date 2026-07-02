package com.lendingplatform.loan.alerting;

import static org.assertj.core.api.Assertions.assertThatCode;

import org.junit.jupiter.api.Test;

class LoggingAlertNotifierTest {

    @Test
    void notify_doesNotThrow() {
        LoggingAlertNotifier notifier = new LoggingAlertNotifier();

        assertThatCode(() -> notifier.notify("some message")).doesNotThrowAnyException();
    }
}
