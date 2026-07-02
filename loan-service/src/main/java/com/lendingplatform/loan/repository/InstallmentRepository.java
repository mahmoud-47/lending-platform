package com.lendingplatform.loan.repository;

import com.lendingplatform.loan.domain.Installment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstallmentRepository extends JpaRepository<Installment, UUID> {
}
