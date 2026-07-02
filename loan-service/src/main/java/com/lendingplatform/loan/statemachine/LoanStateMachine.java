package com.lendingplatform.loan.statemachine;

import com.lendingplatform.loan.domain.Loan;
import com.lendingplatform.loan.domain.LoanStatus;
import com.lendingplatform.loan.exception.InvalidStateTransitionException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class LoanStateMachine {

    private static final Map<LoanStatus, Set<LoanStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(LoanStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(LoanStatus.OPEN, EnumSet.of(LoanStatus.OVERDUE, LoanStatus.CLOSED, LoanStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(LoanStatus.OVERDUE, EnumSet.of(LoanStatus.CLOSED, LoanStatus.WRITTEN_OFF));
        ALLOWED_TRANSITIONS.put(LoanStatus.CLOSED, EnumSet.noneOf(LoanStatus.class));
        ALLOWED_TRANSITIONS.put(LoanStatus.CANCELLED, EnumSet.noneOf(LoanStatus.class));
        ALLOWED_TRANSITIONS.put(LoanStatus.WRITTEN_OFF, EnumSet.noneOf(LoanStatus.class));
    }

    public void transition(Loan loan, LoanStatus target) {
        LoanStatus current = loan.getStatus();
        if (!ALLOWED_TRANSITIONS.get(current).contains(target)) {
            throw new InvalidStateTransitionException(
                    "cannot transition loan " + loan.getLoanRef() + " from " + current + " to " + target);
        }
        loan.setStatus(target);
    }
}
