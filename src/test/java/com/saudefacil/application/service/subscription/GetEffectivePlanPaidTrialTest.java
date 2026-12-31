package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.SubscriptionPlan;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetEffectivePlanPaidTrialTest {

    @Mock
    private SubscriptionRepositoryPort subscriptionRepository;

    @InjectMocks
    private GetEffectivePlanService service;

    @Test
    void paidOneOffWithStaleTrialDate_returnsThePaidPlanNotProfessional() {
        Subscription sub = Subscription.builder()
                .plan(SubscriptionPlan.STARTER)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().plusDays(5))
                .expiresAt(LocalDateTime.now().plusDays(20))
                .build();
        when(subscriptionRepository.findByUserId("u1")).thenReturn(Optional.of(sub));
        assertEquals(SubscriptionPlan.STARTER, service.execute("u1"));
    }

    @Test
    void paidWithTrialDateAlreadyPast_returnsThePaidPlan() {
        Subscription sub = Subscription.builder()
                .plan(SubscriptionPlan.CLINIC)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().minusDays(2))
                .expiresAt(LocalDateTime.now().plusDays(20))
                .build();
        when(subscriptionRepository.findByUserId("u1")).thenReturn(Optional.of(sub));
        assertEquals(SubscriptionPlan.CLINIC, service.execute("u1"));
    }

    @Test
    void trialWithoutPaidPeriod_stillReturnsProfessional() {
        Subscription sub = Subscription.builder()
                .plan(SubscriptionPlan.FREE)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().plusDays(10))
                .build();
        when(subscriptionRepository.findByUserId("u1")).thenReturn(Optional.of(sub));
        assertEquals(SubscriptionPlan.PROFESSIONAL, service.execute("u1"));
    }

    @Test
    void unexpiredTrialAfterPaidPeriodEnded_returnsProfessional() {
        Subscription sub = Subscription.builder()
                .plan(SubscriptionPlan.STARTER)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().plusDays(10))
                .expiresAt(LocalDateTime.now().minusDays(1))
                .build();
        when(subscriptionRepository.findByUserId("u1")).thenReturn(Optional.of(sub));
        assertEquals(SubscriptionPlan.PROFESSIONAL, service.execute("u1"));
    }
}
