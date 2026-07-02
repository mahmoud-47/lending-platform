package com.lendingplatform.loan.statemachine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lendingplatform.loan.domain.BillingCycleType;
import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.domain.RepaymentStructure;
import com.lendingplatform.loan.domain.TenureType;
import com.lendingplatform.loan.exception.InvalidStateTransitionException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LoanStateMachineTest {

    private final LoanStateMachine stateMachine = new LoanStateMachine();

    private Loan newLoan() {
        return new Loan(
                "LN-1", UUID.randomUUID(), UUID.randomUUID(), BigDecimal.valueOf(1000),
                RepaymentStructure.LUMP_SUM, BillingCycleType.INDIVIDUAL, TenureType.DAYS, 30,
                Instant.now(), LocalDate.now().plusDays(30));
    }

    @Test
    void openCanTransitionToOverdueClosedOrCancelled() {
        assertThatCode(() -> stateMachine.transition(newLoan(), LoanStatus.OVERDUE)).doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.transition(newLoan(), LoanStatus.CLOSED)).doesNotThrowAnyException();
        assertThatCode(() -> stateMachine.transition(newLoan(), LoanStatus.CANCELLED)).doesNotThrowAnyException();
    }

    @Test
    void overdueCanTransitionToClosedOrWrittenOff() {
        Loan loan = newLoan();
        stateMachine.transition(loan, LoanStatus.OVERDUE);

        assertThatCode(() -> stateMachine.transition(loan, LoanStatus.WRITTEN_OFF)).doesNotThrowAnyException();
    }

    @Test
    void terminalStatesRejectAnyTransition() {
        Loan loan = newLoan();
        stateMachine.transition(loan, LoanStatus.CLOSED);

        assertThatThrownBy(() -> stateMachine.transition(loan, LoanStatus.OVERDUE))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void openCannotJumpDirectlyToWrittenOff() {
        Loan loan = newLoan();

        assertThatThrownBy(() -> stateMachine.transition(loan, LoanStatus.WRITTEN_OFF))
                .isInstanceOf(InvalidStateTransitionException.class);
    }

    @Test
    void successfulTransitionUpdatesLoanStatus() {
        Loan loan = newLoan();

        stateMachine.transition(loan, LoanStatus.OVERDUE);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);
    }
}
