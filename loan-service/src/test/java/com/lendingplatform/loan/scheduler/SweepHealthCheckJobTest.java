package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.alerting.AlertNotifier;
import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.repository.SweepRunRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SweepHealthCheckJobTest {

    @Mock
    private SweepRunRepository sweepRunRepository;

    @Mock
    private AlertNotifier alertNotifier;

    private SweepConfirmationStatus status;

    private SweepHealthCheckJob job;

    @BeforeEach
    void setUp() {
        status = new SweepConfirmationStatus();
        job = new SweepHealthCheckJob();
        ReflectionTestUtils.setField(job, "sweepRunRepository", sweepRunRepository);
        ReflectionTestUtils.setField(job, "alertNotifier", alertNotifier);
        ReflectionTestUtils.setField(job, "status", status);
        ReflectionTestUtils.setField(job, "confirmationWindowHours", 2L);
    }

    private SweepRun completedRun(String jobName, Instant startedAt) {
        SweepRun run = new SweepRun(jobName, 1);
        ReflectionTestUtils.setField(run, "startedAt", startedAt);
        run.complete(1, 0);
        return run;
    }

    private SweepRun failedRun(String jobName, Instant startedAt) {
        SweepRun run = new SweepRun(jobName, 1);
        ReflectionTestUtils.setField(run, "startedAt", startedAt);
        run.fail("boom");
        return run;
    }

    @Test
    void execute_allJobsNeverRun_marksHealthy() {
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc(anyString())).thenReturn(Optional.empty());

        job.execute(null);

        assertThat(status.isHealthy()).isTrue();
        verify(alertNotifier, never()).notify(any());
    }

    @Test
    void execute_staleRunForOneJob_marksUnhealthyAndAlerts() {
        SweepRun staleRun = completedRun("OVERDUE_SWEEP", Instant.now().minus(Duration.ofHours(30)));
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("OVERDUE_SWEEP")).thenReturn(Optional.of(staleRun));
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("WRITE_OFF_SWEEP")).thenReturn(Optional.empty());
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("DUE_DATE_REMINDER")).thenReturn(Optional.empty());

        job.execute(null);

        assertThat(status.isHealthy()).isFalse();
        verify(alertNotifier).notify(any());
    }

    @Test
    void execute_recentButFailedRun_marksUnhealthy() {
        SweepRun failed = failedRun("WRITE_OFF_SWEEP", Instant.now());
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("OVERDUE_SWEEP")).thenReturn(Optional.empty());
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("WRITE_OFF_SWEEP")).thenReturn(Optional.of(failed));
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("DUE_DATE_REMINDER")).thenReturn(Optional.empty());

        job.execute(null);

        assertThat(status.isHealthy()).isFalse();
        verify(alertNotifier).notify(any());
    }

    @Test
    void execute_allJobsRecentlyCompleted_marksHealthy() {
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("OVERDUE_SWEEP"))
                .thenReturn(Optional.of(completedRun("OVERDUE_SWEEP", Instant.now())));
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("WRITE_OFF_SWEEP"))
                .thenReturn(Optional.of(completedRun("WRITE_OFF_SWEEP", Instant.now())));
        when(sweepRunRepository.findTopByJobNameOrderByStartedAtDesc("DUE_DATE_REMINDER"))
                .thenReturn(Optional.of(completedRun("DUE_DATE_REMINDER", Instant.now())));

        job.execute(null);

        assertThat(status.isHealthy()).isTrue();
        verify(alertNotifier, never()).notify(any());
    }
}
