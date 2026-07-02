package com.lendingplatform.loan.scheduler;

import com.lendingplatform.loan.alerting.AlertNotifier;
import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.domain.SweepRunStatus;
import com.lendingplatform.loan.repository.SweepRunRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

/**
 * Runs hourly. This IS the "confirmation service" from the original resilience notes - not a
 * separate microservice, just a self-check reading loan-service's own sweep_run table. See
 * ARCHITECTURE.md "Why no dedicated confirmation/alerting microservice?". Field-injected -
 * see AbstractSweepJob for why (Quartz owns instantiation for this class too).
 */
@DisallowConcurrentExecution
public class SweepHealthCheckJob implements Job {

    private static final List<String> MONITORED_JOBS = List.of("OVERDUE_SWEEP", "WRITE_OFF_SWEEP", "DUE_DATE_REMINDER");

    @Value("${app.sweep.confirmation-window-hours}")
    private long confirmationWindowHours;

    @Autowired
    private SweepRunRepository sweepRunRepository;
    @Autowired
    private AlertNotifier alertNotifier;
    @Autowired
    private SweepConfirmationStatus status;

    @Override
    public void execute(JobExecutionContext context) {
        Duration maxAge = Duration.ofHours(24 + confirmationWindowHours);
        boolean allHealthy = true;

        for (String jobName : MONITORED_JOBS) {
            Optional<SweepRun> mostRecent = sweepRunRepository.findTopByJobNameOrderByStartedAtDesc(jobName);
            if (mostRecent.isEmpty()) {
                continue; // never having run yet (e.g. fresh deployment) is not itself an alertable condition
            }

            SweepRun run = mostRecent.get();
            boolean stale = Duration.between(run.getStartedAt(), Instant.now()).compareTo(maxAge) > 0;
            boolean unresolvedFailure = run.getStatus() == SweepRunStatus.FAILED;

            if (stale || unresolvedFailure) {
                allHealthy = false;
                alertNotifier.notify(String.format(
                        "%s has not completed successfully (last attempt: %s, status: %s)",
                        jobName, run.getStartedAt(), run.getStatus()));
            }
        }

        if (allHealthy) {
            status.markHealthy();
        } else {
            status.markUnhealthy("one or more sweep jobs have not completed successfully, see logs");
        }
    }
}
