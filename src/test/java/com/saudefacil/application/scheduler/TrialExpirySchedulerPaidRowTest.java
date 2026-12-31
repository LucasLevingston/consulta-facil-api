package com.saudefacil.application.scheduler;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrialExpirySchedulerPaidRowTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;

    TrialExpiryScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new TrialExpiryScheduler(subscriptionRepository);
    }

    private Subscription oneOffPaidOverStaleTrial(String id) {
        return Subscription.builder()
                .id(id)
                .user(User.builder().id("u-" + id).name("User " + id).build())
                .planId("pro")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().minusDays(1))
                .expiresAt(LocalDateTime.now().plusDays(20))
                .mpPaymentId("1001")
                .build();
    }

    @Test
    void paidRowWithStaleTrialDate_keepsPlanAndOnlyClearsTrialDate() {
        Subscription sub = oneOffPaidOverStaleTrial("sub-1");
        LocalDateTime expiry = sub.getExpiresAt();
        when(subscriptionRepository.findExpiredTrialsBefore(any(LocalDateTime.class)))
                .thenReturn(List.of(sub));

        scheduler.expireTrials();

        assertThat(sub.getPlan()).isEqualTo(SubscriptionPlan.PROFESSIONAL);
        assertThat(sub.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);
        assertThat(sub.getTrialEndsAt()).isNull();
        assertThat(sub.getExpiresAt()).isEqualTo(expiry);
        verify(subscriptionRepository).save(sub);
    }

    @Test
    void paidRowWithStaleTrialDate_isNotDowngradedToFree() {
        Subscription sub = oneOffPaidOverStaleTrial("sub-2");
        when(subscriptionRepository.findExpiredTrialsBefore(any(LocalDateTime.class)))
                .thenReturn(List.of(sub));

        scheduler.expireTrials();

        verify(subscriptionRepository, never()).save(argThat(s ->
                s.getPlan() == SubscriptionPlan.FREE || s.getStatus() == SubscriptionStatus.EXPIRED));
    }

    @Test
    void trialRowWithoutPaidPeriod_isStillDowngraded() {
        Subscription trial = Subscription.builder()
                .id("sub-3")
                .user(User.builder().id("u-3").name("User 3").build())
                .planId("free")
                .plan(SubscriptionPlan.PROFESSIONAL)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().minusDays(1))
                .build();
        when(subscriptionRepository.findExpiredTrialsBefore(any(LocalDateTime.class)))
                .thenReturn(List.of(trial));

        scheduler.expireTrials();

        assertThat(trial.getPlan()).isEqualTo(SubscriptionPlan.FREE);
        assertThat(trial.getStatus()).isEqualTo(SubscriptionStatus.EXPIRED);
    }
}
