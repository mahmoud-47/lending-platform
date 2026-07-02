package com.lendingplatform.loan.scheduler;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("sweepConfirmationHealth")
public class SweepConfirmationHealthIndicator implements HealthIndicator {

    private final SweepConfirmationStatus status;

    public SweepConfirmationHealthIndicator(SweepConfirmationStatus status) {
        this.status = status;
    }

    @Override
    public Health health() {
        if (status.isHealthy()) {
            return Health.up().build();
        }
        return Health.down().withDetail("reason", status.getReason()).build();
    }
}
