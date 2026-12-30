package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PlanCreditTest {

    private final LocalDateTime now = LocalDateTime.of(2027, 3, 10, 12, 0);

    private Subscription paid(String value, int daysUsed, int daysLeft) {
        return Subscription.builder()
                .status(SubscriptionStatus.ACTIVE)
                .paidPeriod(new PaidPeriod(new BigDecimal(value), now.minusDays(daysUsed), now.plusDays(daysLeft)))
                .build();
    }

    private PlanCredit credit(Subscription sub, String price, int planDays) {
        return PlanCredit.of(sub, new BigDecimal(price), planDays, now).orElseThrow();
    }

    @Test
    void halfUsedMonth_becomesAQuarterOfADoublePricedMonth_roundedUpToMidnight() {
        PlanCredit credit = credit(paid("100.00", 15, 15), "200.00", 30);

        assertThat(credit.value()).isEqualByComparingTo("50");
        assertThat(credit.paidUntil()).isEqualTo(now.plusDays(7).plusHours(12));
        assertThat(credit.accessUntil()).isEqualTo(LocalDateTime.of(2027, 3, 18, 0, 0));
        assertThat(credit.days(now)).isEqualTo(8);
        assertThat(credit.firstChargeAt()).isEqualTo(credit.accessUntil());
    }

    @Test
    void samePrice_keepsTheSameTime() {
        assertThat(credit(paid("149.90", 20, 10), "149.90", 30).paidUntil()).isEqualTo(now.plusDays(10));
    }

    @Test
    void changingBackAndForth_doesNotCreateValue() {
        Subscription sub = paid("149.90", 20, 10);
        for (int i = 0; i < 20; i++) {
            PlanCredit next = credit(sub, i % 2 == 0 ? "997.00" : "149.90", i % 2 == 0 ? 365 : 30);
            sub.setPaidPeriod(new PaidPeriod(next.value(), now, next.paidUntil()));
        }

        assertThat(sub.getPaidPeriod().remainingValue(now)).isBetween(
                new BigDecimal("49.96"), new BigDecimal("49.97"));
    }

    @Test
    void longCredit_accessAndFirstChargeEndTogetherWithinTheMercadoPagoLimit() {
        PlanCredit credit = credit(paid("2000.00", 0, 365), "20.00", 30);

        // The exact end is 3000 days out, but access stops where the first charge starts.
        assertThat(credit.paidUntil()).isEqualTo(now.plusDays(3000));
        assertThat(credit.accessUntil()).isEqualTo(now.plusDays(729));
        assertThat(credit.firstChargeAt()).isEqualTo(credit.accessUntil());
        assertThat(credit.days(now)).isEqualTo(729);
    }

    @Test
    void longCredit_valueBeyondTheCapIsKeptNotForfeited() {
        PlanCredit credit = credit(paid("2000.00", 0, 365), "20.00", 30);

        PaidPeriod balance = new PaidPeriod(credit.value(), now, credit.paidUntil());
        assertThat(balance.remainingValue(now)).isEqualByComparingTo("2000");
    }

    @Test
    void noCredit_forTrialExpiredPeriodInactiveSubscriptionOrFreeTarget() {
        Subscription trial = Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).trialEndsAt(now.plusDays(10)).build();
        Subscription cancelled = paid("100.00", 15, 15);
        cancelled.setStatus(SubscriptionStatus.CANCELLED);
        BigDecimal price = new BigDecimal("100.00");

        assertThat(PlanCredit.of(trial, price, 30, now)).isEmpty();
        assertThat(PlanCredit.of(cancelled, price, 30, now)).isEmpty();
        assertThat(PlanCredit.of(paid("100.00", 31, -1), price, 30, now)).isEmpty();
        assertThat(PlanCredit.of(paid("100.00", 15, 15), BigDecimal.ZERO, 30, now)).isEmpty();
        assertThat(new PaidPeriod().remainingValue(now)).isZero();
    }
}
