package com.lendingplatform.loan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A row here is the "confirmation" that a sweep job ran - see ARCHITECTURE.md
 * "Resilience & Reliability". SweepHealthCheckJob reads this table to detect a job that
 * never completed.
 */
@Entity
@Table(name = "sweep_run")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SweepRun {

    @Id
    private UUID id;

    @Column(name = "job_name", nullable = false, length = 30)
    private String jobName;

    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private SweepRunStatus status;

    @Column(name = "loans_processed", nullable = false)
    private int loansProcessed = 0;

    @Column(name = "loans_failed", nullable = false)
    private int loansFailed = 0;

    @Column(name = "error_summary")
    private String errorSummary;

    public SweepRun(String jobName, int attemptNumber) {
        this.id = UUID.randomUUID();
        this.jobName = jobName;
        this.attemptNumber = attemptNumber;
        this.startedAt = Instant.now();
        this.status = SweepRunStatus.RUNNING;
    }

    public void complete(int processed, int failed) {
        this.loansProcessed = processed;
        this.loansFailed = failed;
        this.completedAt = Instant.now();
        this.status = SweepRunStatus.COMPLETED;
    }

    public void fail(String errorSummary) {
        this.errorSummary = errorSummary;
        this.completedAt = Instant.now();
        this.status = SweepRunStatus.FAILED;
    }
}
