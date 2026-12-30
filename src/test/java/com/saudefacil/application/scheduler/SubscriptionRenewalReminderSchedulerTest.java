package com.saudefacil.application.scheduler;

import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.port.out.EmailPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionRenewalReminderSchedulerTest {

    @Mock
    private SubscriptionRepositoryPort subscriptionRepository;

    @Mock
    private EmailPort emailPort;

    @InjectMocks
    private SubscriptionRenewalReminderScheduler scheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scheduler, "appUrl", "http://localhost:3000");
        lenient().when(emailPort.isDeliveryEnabled()).thenReturn(true);
    }

    @Test
    void sendRenewalReminders_noEmailProvider_doesNotSendNorReportSent() {
        User user = User.builder().id("u1").email("pro@test.com").name("Carlos").build();
        Subscription sub = Subscription.builder()
                .id("sub-1").user(user).planId("monthly")
                .status(SubscriptionStatus.ACTIVE).expiresAt(LocalDateTime.now().plusDays(7)).build();
        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of(sub));
        when(emailPort.isDeliveryEnabled()).thenReturn(false);

        scheduler.sendRenewalReminders();

        verify(emailPort, never()).sendSubscriptionRenewalReminder(any(), any(), any(), anyInt(), any());
    }

    @Test
    void sendRenewalReminders_sendsEmailForExpiringSoon() {
        User user = User.builder().id("u1").email("pro@test.com").name("Carlos").build();
        Subscription sub = Subscription.builder()
                .id("sub-1")
                .user(user)
                .planId("clinic-monthly")
                .status(SubscriptionStatus.ACTIVE)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();

        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of(sub));

        scheduler.sendRenewalReminders();

        verify(emailPort).sendSubscriptionRenewalReminder(
                eq("pro@test.com"), eq("Carlos"), eq("Plano Clínica Mensal"), eq(7),
                contains("/planos"));
    }

    @Test
    void sendRenewalReminders_noneExpiringSoon_doesNothing() {
        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of());

        scheduler.sendRenewalReminders();

        verifyNoInteractions(emailPort);
    }

    @Test
    void sendRenewalReminders_emailFailure_continuesOtherSubscriptions() {
        User u1 = User.builder().id("u1").email("ok@test.com").name("Ana").build();
        User u2 = User.builder().id("u2").email("fail@test.com").name("Pedro").build();
        Subscription s1 = Subscription.builder().id("s1").user(u1).planId("monthly")
                .status(SubscriptionStatus.ACTIVE).expiresAt(LocalDateTime.now().plusDays(7)).build();
        Subscription s2 = Subscription.builder().id("s2").user(u2).planId("yearly")
                .status(SubscriptionStatus.ACTIVE).expiresAt(LocalDateTime.now().plusDays(7)).build();

        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of(s1, s2));
        doThrow(new RuntimeException("SES error")).when(emailPort)
                .sendSubscriptionRenewalReminder(eq("ok@test.com"), any(), any(), anyInt(), any());

        scheduler.sendRenewalReminders();

        verify(emailPort, times(2)).sendSubscriptionRenewalReminder(any(), any(), any(), anyInt(), any());
    }

    @Test
    void sendRenewalReminders_unknownPlanId_fallsBackToPlanIdAsLabel() {
        User user = User.builder().id("u1").email("x@test.com").name("Xena").build();
        Subscription sub = Subscription.builder()
                .id("sub-x")
                .user(user)
                .planId("enterprise")
                .status(SubscriptionStatus.ACTIVE)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();

        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of(sub));

        scheduler.sendRenewalReminders();

        verify(emailPort).sendSubscriptionRenewalReminder(
                eq("x@test.com"), eq("Xena"), eq("enterprise"), eq(7), any());
    }

    @Test
    void sendRenewalReminders_cancelAtPeriodEndSubscription_isStillReminded() {
        User user = User.builder().id("u1").email("cancel@test.com").name("Bia").build();
        Subscription sub = Subscription.builder()
                .id("sub-cancel").user(user).planId("monthly")
                .status(SubscriptionStatus.ACTIVE)
                .cancelAtPeriodEnd(true)
                .expiresAt(LocalDateTime.now().plusDays(7))
                .build();
        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of(sub));

        scheduler.sendRenewalReminders();

        verify(emailPort).sendSubscriptionRenewalReminder(
                eq("cancel@test.com"), eq("Bia"), eq("Plano Pro Mensal"), eq(7), contains("/planos"));
    }

    @Test
    void sendRenewalReminders_queriesOnlyTheSevenDaysAheadCalendarDay() {
        when(subscriptionRepository.findActiveExpiringBetween(any(), any())).thenReturn(List.of());

        scheduler.sendRenewalReminders();

        ArgumentCaptor<LocalDateTime> from = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> to = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(subscriptionRepository).findActiveExpiringBetween(from.capture(), to.capture());
        LocalDate expiryDay = LocalDate.now().plusDays(7);
        assertThat(from.getValue()).isEqualTo(expiryDay.atStartOfDay());
        // Window ends one microsecond before the next midnight, so a run never overlaps the next day's window.
        assertThat(to.getValue()).isEqualTo(expiryDay.plusDays(1).atStartOfDay().minus(1, ChronoUnit.MICROS));
    }
}
