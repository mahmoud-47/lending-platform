package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SweepConfirmationStatusTest {

    @Test
    void newInstance_startsHealthy() {
        SweepConfirmationStatus status = new SweepConfirmationStatus();

        assertThat(status.isHealthy()).isTrue();
        assertThat(status.getReason()).isNull();
    }

    @Test
    void markUnhealthy_setsReasonAndFlipsHealthy() {
        SweepConfirmationStatus status = new SweepConfirmationStatus();

        status.markUnhealthy("boom");

        assertThat(status.isHealthy()).isFalse();
        assertThat(status.getReason()).isEqualTo("boom");
    }

    @Test
    void markHealthy_afterUnhealthy_restoresHealthy() {
        SweepConfirmationStatus status = new SweepConfirmationStatus();
        status.markUnhealthy("boom");

        status.markHealthy();

        assertThat(status.isHealthy()).isTrue();
        assertThat(status.getReason()).isNull();
    }
}
