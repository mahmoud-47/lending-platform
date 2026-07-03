package com.lendingplatform.loan.api;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SweepController.class)
class SweepControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private Scheduler scheduler;

    @Test
    void triggerOverdueSweep_triggersJobAndReturnsAccepted() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/overdue").header("X-User-Role", "ADMIN"))
                .andExpect(status().isAccepted());

        verify(scheduler).triggerJob(eq(JobKey.jobKey("overdueSweepJob")));
    }

    @Test
    void triggerWriteOffSweep_triggersJobAndReturnsAccepted() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/write-off").header("X-User-Role", "ADMIN"))
                .andExpect(status().isAccepted());

        verify(scheduler).triggerJob(eq(JobKey.jobKey("writeOffSweepJob")));
    }

    @Test
    void triggerDueDateReminder_triggersJobAndReturnsAccepted() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/due-date-reminder").header("X-User-Role", "ADMIN"))
                .andExpect(status().isAccepted());

        verify(scheduler).triggerJob(eq(JobKey.jobKey("dueDateReminderJob")));
    }

    @Test
    void triggerPostDisbursementFeeSweep_triggersJobAndReturnsAccepted() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/post-disbursement-fees").header("X-User-Role", "ADMIN"))
                .andExpect(status().isAccepted());

        verify(scheduler).triggerJob(eq(JobKey.jobKey("postDisbursementFeeSweepJob")));
    }

    @Test
    void triggerOverdueSweep_schedulerThrows_fallsThroughToUnhandledExceptionHandler() throws Exception {
        doThrow(new SchedulerException("boom")).when(scheduler).triggerJob(eq(JobKey.jobKey("overdueSweepJob")));

        // SchedulerException is a checked exception not declared in GlobalExceptionHandler, so it
        // is caught by the catch-all @ExceptionHandler(Exception.class) and mapped to a generic 500.
        mockMvc.perform(post("/api/v1/loans/sweep/overdue").header("X-User-Role", "ADMIN"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"))
                .andExpect(jsonPath("$.message").value("an unexpected error occurred"));
    }

    @Test
    void triggerOverdueSweep_customerRole_returns403AndNeverTriggersScheduler() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/overdue").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());

        verify(scheduler, never()).triggerJob(eq(JobKey.jobKey("overdueSweepJob")));
    }

    @Test
    void triggerWriteOffSweep_customerRole_returns403AndNeverTriggersScheduler() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/write-off").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());

        verify(scheduler, never()).triggerJob(eq(JobKey.jobKey("writeOffSweepJob")));
    }

    @Test
    void triggerDueDateReminder_customerRole_returns403AndNeverTriggersScheduler() throws Exception {
        mockMvc.perform(post("/api/v1/loans/sweep/due-date-reminder").header("X-User-Role", "CUSTOMER"))
                .andExpect(status().isForbidden());

        verify(scheduler, never()).triggerJob(eq(JobKey.jobKey("dueDateReminderJob")));
    }
}
