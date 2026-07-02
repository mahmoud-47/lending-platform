package com.lendingplatform.loan.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class SweepControllerTest {

    @Mock
    private Scheduler scheduler;

    private SweepController controller;

    @BeforeEach
    void setUp() {
        controller = new SweepController(scheduler);
    }

    @Test
    void triggerOverdueSweep_triggersJobAndReturnsAccepted() throws SchedulerException {
        ResponseEntity<Void> response = controller.triggerOverdueSweep();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        verify(scheduler).triggerJob(eq(JobKey.jobKey("overdueSweepJob")));
    }

    @Test
    void triggerWriteOffSweep_triggersJobAndReturnsAccepted() throws SchedulerException {
        ResponseEntity<Void> response = controller.triggerWriteOffSweep();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        verify(scheduler).triggerJob(eq(JobKey.jobKey("writeOffSweepJob")));
    }

    @Test
    void triggerDueDateReminder_triggersJobAndReturnsAccepted() throws SchedulerException {
        ResponseEntity<Void> response = controller.triggerDueDateReminder();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
        verify(scheduler).triggerJob(eq(JobKey.jobKey("dueDateReminderJob")));
    }

    @Test
    void triggerOverdueSweep_propagatesSchedulerException() throws SchedulerException {
        doThrow(new SchedulerException("boom")).when(scheduler).triggerJob(eq(JobKey.jobKey("overdueSweepJob")));

        assertThatThrownBy(() -> controller.triggerOverdueSweep()).isInstanceOf(SchedulerException.class);
    }

    @Test
    void triggerWriteOffSweep_propagatesSchedulerException() throws SchedulerException {
        doThrow(new SchedulerException("boom")).when(scheduler).triggerJob(eq(JobKey.jobKey("writeOffSweepJob")));

        assertThatThrownBy(() -> controller.triggerWriteOffSweep()).isInstanceOf(SchedulerException.class);
    }

    @Test
    void triggerDueDateReminder_propagatesSchedulerException() throws SchedulerException {
        doThrow(new SchedulerException("boom")).when(scheduler).triggerJob(eq(JobKey.jobKey("dueDateReminderJob")));

        assertThatThrownBy(() -> controller.triggerDueDateReminder()).isInstanceOf(SchedulerException.class);
    }
}
