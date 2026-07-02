package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.SweepRun;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SweepRunRepository extends JpaRepository<SweepRun, UUID> {

    Optional<SweepRun> findTopByJobNameOrderByStartedAtDesc(String jobName);
}
