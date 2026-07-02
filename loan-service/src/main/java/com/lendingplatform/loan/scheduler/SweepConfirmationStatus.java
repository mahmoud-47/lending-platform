package com.lendingplatform.loan.scheduler;

import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;

/**
 * Shared between SweepHealthCheckJob (writer) and the /actuator/health indicator (reader).
 */
@Component
public class SweepConfirmationStatus {

    private final AtomicReference<String> unhealthyReason = new AtomicReference<>(null);

    public void markHealthy() {
        unhealthyReason.set(null);
    }

    public void markUnhealthy(String reason) {
        unhealthyReason.set(reason);
    }

    public boolean isHealthy() {
        return unhealthyReason.get() == null;
    }

    public String getReason() {
        return unhealthyReason.get();
    }
}
