package com.lendingplatform.loan.scheduler;

import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.repository.SweepRunRepository;
import java.time.Instant;
import java.util.Date;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

/**
 * Shared retry/confirmation scaffolding for every sweep job - see ARCHITECTURE.md "Sweep Job
 * Retry, Idempotency, and Confirmation". Each sweep_run row is the "confirmation" that a run
 * happened; SweepHealthCheckJob reads this table separately to detect a run that never
 * completed. A failed attempt is retried after a fixed delay, up to a configured maximum,
 * by scheduling a one-off trigger for the same job with an incremented attempt number.
 *
 * <p>Uses field injection rather than this project's usual constructor injection: Quartz
 * instantiates Job classes itself via a no-arg constructor before Spring gets a chance to
 * autowire them (see AutowiringSpringBeanJobFactory), so constructor injection is not an
 * option for this specific integration point.
 */
public abstract class AbstractSweepJob implements Job {

    private static final String ATTEMPT_NUMBER_KEY = "attemptNumber";

    private static final Logger log = LoggerFactory.getLogger(AbstractSweepJob.class);

    @Value("${app.sweep.retry-delay-minutes}")
    private long retryDelayMinutes;

    @Value("${app.sweep.max-attempts}")
    private int maxAttempts;

    @Autowired
    private SweepRunRepository sweepRunRepository;

    protected abstract String jobName();

    protected abstract SweepResult doExecute();

    @Override
    public void execute(JobExecutionContext context) throws JobExecutionException {
        int attemptNumber = context.getMergedJobDataMap().containsKey(ATTEMPT_NUMBER_KEY)
                ? context.getMergedJobDataMap().getInt(ATTEMPT_NUMBER_KEY)
                : 1;

        SweepRun run = new SweepRun(jobName(), attemptNumber);
        sweepRunRepository.save(run);

        try {
            SweepResult result = doExecute();
            if (result.failed() > 0) {
                // doExecute() catches per-loan exceptions internally so it never throws itself;
                // without this check a run where every loan failed would still be recorded as
                // COMPLETED and never retried. Any failure marks the whole run FAILED so the
                // retry (and, ultimately, SweepHealthCheckJob) mechanisms actually engage -
                // safe to retry the entire job since every loan-level operation is idempotent.
                run.setLoansProcessed(result.processed());
                run.setLoansFailed(result.failed());
                throw new IllegalStateException(
                        result.failed() + " of " + (result.processed() + result.failed()) + " loans failed");
            }
            run.complete(result.processed(), result.failed());
            sweepRunRepository.save(run);
            log.info("{} attempt {} completed: {} processed, {} failed", jobName(), attemptNumber, result.processed(), result.failed());
        } catch (Exception ex) {
            run.fail(ex.getMessage());
            sweepRunRepository.save(run);
            log.error("{} attempt {} failed: {}", jobName(), attemptNumber, ex.getMessage(), ex);

            if (attemptNumber < maxAttempts) {
                scheduleRetry(context, attemptNumber + 1);
            } else {
                log.error("{} exhausted {} attempts, giving up until the next scheduled run", jobName(), maxAttempts);
            }
        }
    }

    private void scheduleRetry(JobExecutionContext context, int nextAttempt) throws JobExecutionException {
        try {
            Scheduler scheduler = context.getScheduler();
            JobKey jobKey = context.getJobDetail().getKey();

            JobDataMap retryData = new JobDataMap();
            retryData.put(ATTEMPT_NUMBER_KEY, nextAttempt);

            Trigger retryTrigger = TriggerBuilder.newTrigger()
                    .forJob(jobKey)
                    .withIdentity(jobKey.getName() + "-retry-" + nextAttempt + "-" + System.nanoTime(), "retry")
                    .usingJobData(retryData)
                    .startAt(Date.from(Instant.now().plusSeconds(retryDelayMinutes * 60)))
                    .withSchedule(SimpleScheduleBuilder.simpleSchedule().withMisfireHandlingInstructionFireNow())
                    .build();

            scheduler.scheduleJob(retryTrigger);
            log.info("{} scheduled retry attempt {} in {} minutes", jobName(), nextAttempt, retryDelayMinutes);
        } catch (org.quartz.SchedulerException e) {
            throw new JobExecutionException("failed to schedule retry for " + jobName(), e);
        }
    }
}
