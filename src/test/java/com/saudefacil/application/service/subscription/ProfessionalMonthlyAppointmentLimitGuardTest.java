package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.exception.MonthlyAppointmentLimitExceededException;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfessionalMonthlyAppointmentLimitGuardTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock PlanRepositoryPort planRepository;
    @Mock AppointmentRepositoryPort appointmentRepository;

    @InjectMocks ProfessionalMonthlyAppointmentLimitGuard guard;

    private final LocalDateTime scheduledAt = LocalDateTime.of(2027, 1, 15, 10, 0);
    private final ProfessionalProfile professional = ProfessionalProfile.builder()
            .id("prof-1").user(User.builder().id("pro-user-1").build()).build();

    private final Plan freePlan = Plan.builder().id("plan-free").tier("FREE").maxAppointments(15).build();
    private final Plan proPlan = Plan.builder().id("plan-pro").tier("PRO").maxAppointments(200).build();

    private void appointmentsThisMonth(int count, AppointmentStatus status) {
        List<Appointment> appointments = IntStream.range(0, count)
                .mapToObj(i -> Appointment.builder().status(status).build())
                .toList();
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(appointments);
    }

    @Test
    void blocksNewAppointmentWhenFreePlanLimitIsReached() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan, proPlan));
        appointmentsThisMonth(15, AppointmentStatus.CONFIRMED);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 15 consultas por mês")
                .hasMessageContaining("próximo mês");
    }

    @Test
    void allowsNewAppointmentBelowTheLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan));
        appointmentsThisMonth(14, AppointmentStatus.COMPLETED);

        assertThatCode(() -> guard.ensureCanCreate(professional, scheduledAt)).doesNotThrowAnyException();
    }

    @Test
    void canceledAppointmentsDoNotCountTowardTheLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan));
        List<Appointment> appointments = IntStream.range(0, 15)
                .mapToObj(i -> Appointment.builder()
                        .status(i == 0 ? AppointmentStatus.CANCELED : AppointmentStatus.PENDING).build())
                .toList();
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(appointments);

        assertThatCode(() -> guard.ensureCanCreate(professional, scheduledAt)).doesNotThrowAnyException();
    }

    @Test
    void countsOnlyTheMonthOfTheNewAppointment() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan));
        appointmentsThisMonth(0, AppointmentStatus.PENDING);

        guard.ensureCanCreate(professional, scheduledAt);

        verify(appointmentRepository).findByProfessionalIdAndScheduledAtBetween("prof-1",
                LocalDateTime.of(2027, 1, 1, 0, 0),
                LocalDateTime.of(2027, 1, 31, 23, 59, 59, 999_999_999));
    }

    @Test
    void activeSubscriptionUsesItsOwnPlanLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("plan-pro").build()));
        when(planRepository.findById("plan-pro")).thenReturn(Optional.of(proPlan));
        appointmentsThisMonth(200, AppointmentStatus.CONFIRMED);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 200");
    }

    @Test
    void trialUsesTheProPlanLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("free")
                .trialEndsAt(LocalDateTime.now().plusDays(7)).build()));
        when(planRepository.findAll()).thenReturn(List.of(freePlan, proPlan));
        appointmentsThisMonth(20, AppointmentStatus.CONFIRMED);

        assertThatCode(() -> guard.ensureCanCreate(professional, scheduledAt)).doesNotThrowAnyException();
    }

    @Test
    void freePlanStoredBySlugStillHasItsLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("free")
                .trialEndsAt(LocalDateTime.now().minusDays(1)).build()));
        when(planRepository.findById("free")).thenReturn(Optional.empty());
        when(planRepository.findBySlug("free")).thenReturn(Optional.of(freePlan));
        appointmentsThisMonth(15, AppointmentStatus.CONFIRMED);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class);
    }

    @Test
    void activeSubscriptionWithUnknownPlanFallsBackToFreePlanLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("ghost-plan").build()));
        when(planRepository.findById("ghost-plan")).thenReturn(Optional.empty());
        when(planRepository.findBySlug("ghost-plan")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan, proPlan));
        appointmentsThisMonth(15, AppointmentStatus.CONFIRMED);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 15");
    }

    @Test
    void activeSubscriptionWithUnknownPlanBelowFreeLimitIsAllowed() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("ghost-plan").build()));
        when(planRepository.findById("ghost-plan")).thenReturn(Optional.empty());
        when(planRepository.findBySlug("ghost-plan")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan, proPlan));
        appointmentsThisMonth(14, AppointmentStatus.CONFIRMED);

        assertThatCode(() -> guard.ensureCanCreate(professional, scheduledAt)).doesNotThrowAnyException();
    }

    @Test
    void activeSubscriptionStoredBySlugUsesThatPlanLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("pro").build()));
        when(planRepository.findById("pro")).thenReturn(Optional.empty());
        when(planRepository.findBySlug("pro")).thenReturn(Optional.of(proPlan));
        appointmentsThisMonth(200, AppointmentStatus.CONFIRMED);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 200");
    }

    @Test
    void planWithoutMonthlyLimitIsNeverBlocked() {
        Plan clinic = Plan.builder().id("plan-clinic").tier("CLINIC").maxAppointments(null).build();
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("plan-clinic").build()));
        when(planRepository.findById("plan-clinic")).thenReturn(Optional.of(clinic));

        assertThatCode(() -> guard.ensureCanCreate(professional, scheduledAt)).doesNotThrowAnyException();
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void expiredSubscriptionFallsBackToFreePlanLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.CANCELLED).planId("plan-pro").build()));
        when(planRepository.findAll()).thenReturn(List.of(freePlan));
        appointmentsThisMonth(15, AppointmentStatus.CONFIRMED);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 15");
        verify(planRepository, never()).findById(anyString());
    }

    private void appointmentsInTargetMonth(List<Appointment> appointments) {
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(appointments);
    }

    @Test
    void rescheduleWithinTheSameMonthIsNeverBlocked() {
        Appointment moved = Appointment.builder().id("appt-1").status(AppointmentStatus.CONFIRMED)
                .scheduledAt(LocalDateTime.of(2027, 1, 10, 9, 0)).build();

        assertThatCode(() -> guard.ensureCanReschedule(professional, moved, scheduledAt))
                .doesNotThrowAnyException();
        verifyNoInteractions(appointmentRepository, subscriptionRepository);
    }

    @Test
    void rescheduleIntoAnotherMonthIsBlockedWhenThatMonthIsFull() {
        Appointment moved = Appointment.builder().id("appt-1").status(AppointmentStatus.CONFIRMED)
                .scheduledAt(LocalDateTime.of(2026, 12, 20, 9, 0)).build();
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan));
        appointmentsInTargetMonth(IntStream.range(0, 15)
                .mapToObj(i -> Appointment.builder().id("other-" + i).status(AppointmentStatus.CONFIRMED).build())
                .toList());

        assertThatThrownBy(() -> guard.ensureCanReschedule(professional, moved, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 15");
    }

    @Test
    void rescheduleIntoAnotherMonthDoesNotCountTheMovedAppointment() {
        Appointment moved = Appointment.builder().id("appt-1").status(AppointmentStatus.CONFIRMED)
                .scheduledAt(LocalDateTime.of(2026, 12, 20, 9, 0)).build();
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.empty());
        when(planRepository.findAll()).thenReturn(List.of(freePlan));
        List<Appointment> sameMonth = new java.util.ArrayList<>();
        sameMonth.add(Appointment.builder().id("appt-1").status(AppointmentStatus.CONFIRMED).build());
        IntStream.range(0, 14).forEach(i -> sameMonth.add(
                Appointment.builder().id("other-" + i).status(AppointmentStatus.PENDING).build()));
        appointmentsInTargetMonth(sameMonth);

        assertThatCode(() -> guard.ensureCanReschedule(professional, moved, scheduledAt))
                .doesNotThrowAnyException();
    }

    @Test
    void rescheduleIntoAnotherMonthWithoutLimitIsAllowed() {
        Appointment moved = Appointment.builder().id("appt-1").status(AppointmentStatus.CONFIRMED)
                .scheduledAt(LocalDateTime.of(2026, 12, 20, 9, 0)).build();
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(Subscription.builder()
                .status(SubscriptionStatus.ACTIVE).planId("plan-clinic").build()));
        when(planRepository.findById("plan-clinic")).thenReturn(Optional.of(
                Plan.builder().id("plan-clinic").tier("CLINIC").maxAppointments(null).build()));

        assertThatCode(() -> guard.ensureCanReschedule(professional, moved, scheduledAt))
                .doesNotThrowAnyException();
        verifyNoInteractions(appointmentRepository);
    }
}
