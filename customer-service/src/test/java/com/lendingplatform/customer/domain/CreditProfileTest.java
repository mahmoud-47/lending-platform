package com.lendingplatform.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CreditProfileTest {

    @Test
    void startsAtMaxScoreAndLowRisk() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());

        assertThat(profile.getCreditScore()).isEqualTo(850);
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.LOW);
    }

    @Test
    void newLoanIncreasesCountsButNotScoreUntilFourthActiveLoan() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());

        profile.registerNewLoan();
        profile.registerNewLoan();
        profile.registerNewLoan();

        assertThat(profile.getTotalLoansCount()).isEqualTo(3);
        assertThat(profile.getActiveLoansCount()).isEqualTo(3);
        assertThat(profile.getCreditScore()).isEqualTo(850);

        profile.registerNewLoan();

        assertThat(profile.getActiveLoansCount()).isEqualTo(4);
        assertThat(profile.getCreditScore()).isEqualTo(800);
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.LOW);
    }

    @Test
    void repaymentReducesActiveCountOnlyWhenLoanCloses() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());
        profile.registerNewLoan();
        profile.registerNewLoan();

        profile.registerRepayment(BigDecimal.valueOf(100), false);
        assertThat(profile.getActiveLoansCount()).isEqualTo(2);
        assertThat(profile.getTotalRepaidAmount()).isEqualByComparingTo("100");

        profile.registerRepayment(BigDecimal.valueOf(900), true);
        assertThat(profile.getActiveLoansCount()).isEqualTo(1);
        assertThat(profile.getTotalRepaidAmount()).isEqualByComparingTo("1000");
    }

    @Test
    void writeOffDropsScoreByOneHundredPerDefault() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());
        profile.registerNewLoan();

        profile.registerWriteOff();

        assertThat(profile.getDefaultCount()).isEqualTo(1);
        assertThat(profile.getCreditScore()).isEqualTo(750);
        assertThat(profile.getActiveLoansCount()).isEqualTo(0);
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.LOW);
    }

    @Test
    void scoreClampsAtMinimumThreeHundred() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());

        for (int i = 0; i < 10; i++) {
            profile.registerWriteOff();
        }

        assertThat(profile.getCreditScore()).isEqualTo(300);
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.HIGH);
    }

    @Test
    void riskBandTransitionsAtDocumentedThresholds() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());

        // 850 -> 750 (1 default): still LOW
        profile.registerWriteOff();
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.LOW);

        // 750 -> 650 (2 defaults): MEDIUM
        profile.registerWriteOff();
        assertThat(profile.getCreditScore()).isEqualTo(650);
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.MEDIUM);

        // 650 -> 450 (4 defaults): HIGH
        profile.registerWriteOff();
        profile.registerWriteOff();
        assertThat(profile.getCreditScore()).isEqualTo(450);
        assertThat(profile.getRiskBand()).isEqualTo(RiskBand.HIGH);
    }

    @Test
    void activeLoansCountNeverGoesNegative() {
        CreditProfile profile = new CreditProfile(UUID.randomUUID());

        profile.registerRepayment(BigDecimal.TEN, true);

        assertThat(profile.getActiveLoansCount()).isEqualTo(0);
    }
}
