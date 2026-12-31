package com.saudefacil.domain.entity;

import com.saudefacil.domain.enums.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionTrialTest {

    private final LocalDateTime now = LocalDateTime.of(2027, 1, 15, 10, 0);

    @Test
    void runningTrialWithoutPaidPeriod_isInTrial() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(now.plusDays(3)).build();

        assertThat(sub.isInTrial(now)).isTrue();
        assertThat(sub.hasUnexpiredPaidPeriod(now)).isFalse();
    }

    @Test
    void runningTrialButPaidAndUnexpired_isNotInTrial() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(now.plusDays(3)).expiresAt(now.plusDays(20)).build();

        assertThat(sub.hasUnexpiredPaidPeriod(now)).isTrue();
        assertThat(sub.isInTrial(now)).isFalse();
    }

    @Test
    void endedTrial_isNotInTrial() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(now.minusDays(1)).build();

        assertThat(sub.isInTrial(now)).isFalse();
    }

    @Test
    void noTrialDate_isNotInTrial() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.ACTIVE).build();

        assertThat(sub.isInTrial(now)).isFalse();
    }

    @Test
    void expiredPaidPeriod_isNotPaid() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.ACTIVE)
                .expiresAt(now.minusSeconds(1)).build();

        assertThat(sub.hasUnexpiredPaidPeriod(now)).isFalse();
    }

    @Test
    void futureExpiryOnPendingSubscription_isNotPaid() {
        Subscription sub = Subscription.builder().status(SubscriptionStatus.PENDING)
                .expiresAt(now.plusDays(30)).build();

        assertThat(sub.hasUnexpiredPaidPeriod(now)).isFalse();
    }
}
