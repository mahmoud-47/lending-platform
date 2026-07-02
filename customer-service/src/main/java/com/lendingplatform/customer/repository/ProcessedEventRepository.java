package com.lendingplatform.customer.repository;

import com.lendingplatform.customer.domain.ProcessedEvent;
import com.lendingplatform.customer.messaging.LoanEventType;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    boolean existsByLoanIdAndEventTypeAndEventTimestamp(UUID loanId, LoanEventType eventType, Instant eventTimestamp);
}
