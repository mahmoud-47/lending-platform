package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

class SweepConfirmationHealthIndicatorTest {

    @Test
    void health_returnsUpWhenStatusHealthy() {
        SweepConfirmationStatus status = new SweepConfirmationStatus();
        SweepConfirmationHealthIndicator indicator = new SweepConfirmationHealthIndicator(status);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void health_returnsDownWithReasonWhenUnhealthy() {
        SweepConfirmationStatus status = new SweepConfirmationStatus();
        status.markUnhealthy("sweep job stale");
        SweepConfirmationHealthIndicator indicator = new SweepConfirmationHealthIndicator(status);

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("reason", "sweep job stale");
    }
}
