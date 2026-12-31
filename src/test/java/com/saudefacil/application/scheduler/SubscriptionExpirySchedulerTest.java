package com.saudefacil.application.scheduler;

import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionExpirySchedulerTest {

    @Mock
    private SubscriptionRepositoryPort subscriptionRepository;

    @Mock
    private EmailPort emailPort;

    @Mock
    private PlanRepositoryPort planRepository;

    @InjectMocks
    private SubscriptionExpiryScheduler scheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scheduler, "appUrl", "http://localhost:3000");
    }

    @Test
    void expireSubscriptions_marksExpiredAndSendsEmail() {
        User user = User.builder().id("u1").email("user@test.com").name("Maria").build();
        Subscription sub = Subscription.builder()
                .id("sub-1")
                .user(user)
                .planId("pro")
                .status(SubscriptionStatus.ACTIVE)
                .expiresAt(LocalDateTime.now().minusHours(1))
                .build();

        when(subscriptionRepository.findActiveExpiredBefore(any())).thenReturn(List.of(sub));
        when(subscriptionRepository.save(any())).thenReturn(sub);
        when(planRepository.findBySlug("pro")).thenReturn(Optional.of(Plan.builder().slug("pro").name("Pro").build()));

        scheduler.expireSubscriptions();

        verify(subscriptionRepository).save(argThat(s -> s.getStatus() == SubscriptionStatus.EXPIRED));
        verify(emailPort).sendSubscriptionExpired(
                eq("user@test.com"), eq("Maria"), eq("Pro"),
                contains("/planos"));
    }

    @Test
    void expireSubscriptions_planMissingFromCatalog_usesKnownSlugLabel() {
        User user = User.builder().id("u4").email("s@test.com").name("Lia").build();
        Subscription sub = Subscription.builder()
                .id("sub-4").user(user).planId("starter")
                .status(SubscriptionStatus.ACTIVE)
                .expiresAt(LocalDateTime.now().minusHours(1))
                .build();

        when(subscriptionRepository.findActiveExpiredBefore(any())).thenReturn(List.of(sub));
        when(subscriptionRepository.save(any())).thenReturn(sub);

        scheduler.expireSubscriptions();

        verify(emailPort).sendSubscriptionExpired(
                eq("s@test.com"), eq("Lia"), eq("Starter"), contains("/planos"));
    }

    @Test
    void expireSubscriptions_noExpired_doesNothing() {
        when(subscriptionRepository.findActiveExpiredBefore(any())).thenReturn(List.of());

        scheduler.expireSubscriptions();

        verifyNoInteractions(emailPort);
        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void expireSubscriptions_emailFailure_doesNotAbortExpiry() {
        User user = User.builder().id("u2").email("fail@test.com").name("João").build();
        Subscription sub = Subscription.builder()
                .id("sub-2")
                .user(user)
                .planId("yearly")
                .status(SubscriptionStatus.ACTIVE)
                .expiresAt(LocalDateTime.now().minusMinutes(10))
                .build();

        when(subscriptionRepository.findActiveExpiredBefore(any())).thenReturn(List.of(sub));
        when(subscriptionRepository.save(any())).thenReturn(sub);
        doThrow(new RuntimeException("SES error")).when(emailPort)
                .sendSubscriptionExpired(any(), any(), any(), any());

        scheduler.expireSubscriptions();

        verify(subscriptionRepository).save(argThat(s -> s.getStatus() == SubscriptionStatus.EXPIRED));
    }

    private Subscription lapsed(int hoursAgo, boolean cancelAtPeriodEnd) {
        Subscription sub = Subscription.builder()
                .id("sub-3")
                .user(User.builder().id("u3").email("c@test.com").name("Ana").build())
                .planId("monthly")
                .status(SubscriptionStatus.ACTIVE)
                .mpPreapprovalId("pa-3")
                .cancelAtPeriodEnd(cancelAtPeriodEnd)
                .expiresAt(LocalDateTime.now().minusHours(hoursAgo))
                .build();
        when(subscriptionRepository.findActiveExpiredBefore(any())).thenReturn(List.of(sub));
        scheduler.expireSubscriptions();
        return sub;
    }

    @Test
    void expireSubscriptions_cancelAtPeriodEnd_becomesCancelled() {
        assertEquals(SubscriptionStatus.CANCELLED, lapsed(1, true).getStatus());
    }

    @Test
    void expireSubscriptions_cancelAtPeriodEnd_sendsNoRenewEmail() {
        lapsed(1, true);

        verifyNoInteractions(emailPort);
    }

    @Test
    void expireSubscriptions_recurring_waitsForTheRenewalCharge() {
        assertEquals(SubscriptionStatus.ACTIVE, lapsed(1, false).getStatus());
    }

    @Test
    void expireSubscriptions_recurring_expiresAfterTheGracePeriod() {
        assertEquals(SubscriptionStatus.EXPIRED, lapsed(100, false).getStatus());
    }
}
