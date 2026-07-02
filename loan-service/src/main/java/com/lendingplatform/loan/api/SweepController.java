package com.lendingplatform.loan.api;

import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/loans/sweep")
public class SweepController {

    private final Scheduler scheduler;

    public SweepController(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    @PostMapping("/overdue")
    public ResponseEntity<Void> triggerOverdueSweep() throws SchedulerException {
        scheduler.triggerJob(JobKey.jobKey("overdueSweepJob"));
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/write-off")
    public ResponseEntity<Void> triggerWriteOffSweep() throws SchedulerException {
        scheduler.triggerJob(JobKey.jobKey("writeOffSweepJob"));
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/due-date-reminder")
    public ResponseEntity<Void> triggerDueDateReminder() throws SchedulerException {
        scheduler.triggerJob(JobKey.jobKey("dueDateReminderJob"));
        return ResponseEntity.accepted().build();
    }
}
