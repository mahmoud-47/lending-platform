package com.lendingplatform.loan.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.domain.SweepRunStatus;
import com.lendingplatform.loan.repository.SweepRunRepository;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.Trigger;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AbstractSweepJobTest {

    @Mock
    private SweepRunRepository sweepRunRepository;

    @Mock
    private JobExecutionContext context;

    @Mock
    private Scheduler scheduler;

    @Mock
    private JobDetail jobDetail;

    private TestSweepJob job;

    /** save() is called twice on the SAME mutable SweepRun instance, so an ArgumentCaptor would
     * only ever see its final state; snapshot the status at each save() call instead. */
    private List<SweepRunStatus> savedStatuses;

    @BeforeEach
    void setUp() {
        job = new TestSweepJob();
        ReflectionTestUtils.setField(job, "sweepRunRepository", sweepRunRepository);
        ReflectionTestUtils.setField(job, "retryDelayMinutes", 5L);
        ReflectionTestUtils.setField(job, "maxAttempts", 3);
        savedStatuses = new ArrayList<>();
        lenient().when(sweepRunRepository.save(any())).thenAnswer(inv -> {
            SweepRun run = inv.getArgument(0);
            savedStatuses.add(run.getStatus());
            return run;
        });
    }

    @Test
    void execute_happyPath_savesRunningThenCompleted() throws JobExecutionException {
        job.resultToReturn = new SweepResult(5, 0);
        when(context.getMergedJobDataMap()).thenReturn(new JobDataMap());

        job.execute(context);

        verify(sweepRunRepository, times(2)).save(any());
        assertThat(savedStatuses).containsExactly(SweepRunStatus.RUNNING, SweepRunStatus.COMPLETED);

        ArgumentCaptor<SweepRun> captor = ArgumentCaptor.forClass(SweepRun.class);
        verify(sweepRunRepository, atLeastOnce()).save(captor.capture());
        SweepRun finalState = captor.getValue();
        assertThat(finalState.getLoansProcessed()).isEqualTo(5);
        assertThat(finalState.getLoansFailed()).isEqualTo(0);
    }

    /**
     * Regression test for a real bug: doExecute() catches per-loan exceptions internally and
     * always returns a normal SweepResult, so it never throws even when every candidate loan
     * failed. Without the fix, this scenario was silently recorded as COMPLETED and no retry
     * was ever scheduled - the sweep would appear healthy while making zero real progress.
     */
    @Test
    void execute_someLoansFailedWithoutDoExecuteThrowing_marksRunFailedAndSchedulesRetry() throws Exception {
        job.resultToReturn = new SweepResult(3, 2);
        JobDataMap dataMap = new JobDataMap();
        dataMap.put("attemptNumber", 1);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);
        when(context.getScheduler()).thenReturn(scheduler);
        when(context.getJobDetail()).thenReturn(jobDetail);
        when(jobDetail.getKey()).thenReturn(JobKey.jobKey("someJob"));

        job.execute(context);

        assertThat(savedStatuses).containsExactly(SweepRunStatus.RUNNING, SweepRunStatus.FAILED);
        verify(scheduler).scheduleJob(any(Trigger.class));
    }

    @Test
    void execute_everyLoanFailedWithoutDoExecuteThrowing_marksRunFailedAndSchedulesRetry() throws Exception {
        job.resultToReturn = new SweepResult(0, 4);
        JobDataMap dataMap = new JobDataMap();
        dataMap.put("attemptNumber", 1);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);
        when(context.getScheduler()).thenReturn(scheduler);
        when(context.getJobDetail()).thenReturn(jobDetail);
        when(jobDetail.getKey()).thenReturn(JobKey.jobKey("someJob"));

        job.execute(context);

        assertThat(savedStatuses).containsExactly(SweepRunStatus.RUNNING, SweepRunStatus.FAILED);
        verify(scheduler).scheduleJob(any(Trigger.class));
    }

    @Test
    void execute_defaultsAttemptNumberToOneWhenAbsent() throws JobExecutionException {
        job.resultToReturn = new SweepResult(0, 0);
        when(context.getMergedJobDataMap()).thenReturn(new JobDataMap());

        job.execute(context);

        ArgumentCaptor<SweepRun> captor = ArgumentCaptor.forClass(SweepRun.class);
        verify(sweepRunRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(0).getAttemptNumber()).isEqualTo(1);
    }

    @Test
    void execute_failureBelowMaxAttempts_schedulesRetry() throws Exception {
        job.exceptionToThrow = new RuntimeException("boom");
        JobDataMap dataMap = new JobDataMap();
        dataMap.put("attemptNumber", 1);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);
        when(context.getScheduler()).thenReturn(scheduler);
        when(context.getJobDetail()).thenReturn(jobDetail);
        when(jobDetail.getKey()).thenReturn(JobKey.jobKey("someJob"));

        job.execute(context);

        ArgumentCaptor<SweepRun> captor = ArgumentCaptor.forClass(SweepRun.class);
        verify(sweepRunRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(1).getStatus()).isEqualTo(SweepRunStatus.FAILED);
        verify(scheduler).scheduleJob(any(Trigger.class));
    }

    @Test
    void execute_failureAtMaxAttempts_doesNotScheduleRetry() throws Exception {
        job.exceptionToThrow = new RuntimeException("boom");
        JobDataMap dataMap = new JobDataMap();
        dataMap.put("attemptNumber", 3);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);

        job.execute(context);

        ArgumentCaptor<SweepRun> captor = ArgumentCaptor.forClass(SweepRun.class);
        verify(sweepRunRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(1).getStatus()).isEqualTo(SweepRunStatus.FAILED);
        verify(context, never()).getScheduler();
        verify(scheduler, never()).scheduleJob(any(Trigger.class));
    }

    @Test
    void execute_schedulerExceptionDuringRetry_wrapsInJobExecutionException() throws Exception {
        job.exceptionToThrow = new RuntimeException("boom");
        JobDataMap dataMap = new JobDataMap();
        dataMap.put("attemptNumber", 1);
        when(context.getMergedJobDataMap()).thenReturn(dataMap);
        when(context.getScheduler()).thenReturn(scheduler);
        when(context.getJobDetail()).thenReturn(jobDetail);
        when(jobDetail.getKey()).thenReturn(JobKey.jobKey("someJob"));
        when(scheduler.scheduleJob(any(Trigger.class))).thenThrow(new SchedulerException("scheduler down"));

        assertThatThrownBy(() -> job.execute(context)).isInstanceOf(JobExecutionException.class);
    }

    /**
     * Minimal concrete subclass with controllable behavior, used only to exercise the shared
     * retry/confirmation scaffolding in AbstractSweepJob.
     */
    private static class TestSweepJob extends AbstractSweepJob {
        SweepResult resultToReturn = new SweepResult(0, 0);
        RuntimeException exceptionToThrow;

        @Override
        protected String jobName() {
            return "TEST_JOB";
        }

        @Override
        protected SweepResult doExecute() {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return resultToReturn;
        }
    }
}
