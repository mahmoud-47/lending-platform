package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.SweepRun;
import com.lendingplatform.loan.domain.SweepRunStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SweepRunRepository extends JpaRepository<SweepRun, UUID> {

    boolean existsByJobNameAndStatusAndStartedAtAfter(String jobName, SweepRunStatus status, Instant after);
}
