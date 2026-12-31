package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.SubscriptionPlan;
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
import static org.mockito.Mockito.when;

/** The limit of a paid plan applies even while its trial date has not passed yet. */
@ExtendWith(MockitoExtension.class)
class ProfessionalLimitPaidTrialTest {

    @Mock SubscriptionRepositoryPort subscriptionRepository;
    @Mock PlanRepositoryPort planRepository;
    @Mock AppointmentRepositoryPort appointmentRepository;

    @InjectMocks ProfessionalMonthlyAppointmentLimitGuard guard;

    private final LocalDateTime scheduledAt = LocalDateTime.of(2027, 1, 15, 10, 0);
    private final ProfessionalProfile professional = ProfessionalProfile.builder()
            .id("prof-1").user(User.builder().id("pro-user-1").build()).build();

    private final Plan starterPlan = Plan.builder().id("plan-starter").slug("starter")
            .tier("STARTER").maxAppointments(50).build();
    private final Plan proPlan = Plan.builder().id("plan-pro").slug("pro")
            .tier("PRO").maxAppointments(200).build();

    private void appointmentsThisMonth(int count) {
        List<Appointment> appointments = IntStream.range(0, count)
                .mapToObj(i -> Appointment.builder().status(AppointmentStatus.CONFIRMED).build())
                .toList();
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(
                anyString(), any(LocalDateTime.class), any(LocalDateTime.class))).thenReturn(appointments);
    }

    private Subscription paidOverTrial() {
        return Subscription.builder()
                .planId("starter")
                .plan(SubscriptionPlan.STARTER)
                .status(SubscriptionStatus.ACTIVE)
                .trialEndsAt(LocalDateTime.now().plusDays(5))
                .expiresAt(LocalDateTime.now().plusDays(20))
                .build();
    }

    @Test
    void paidPlanStillInTrialWindow_blocksAtThePaidPlanLimitNotProLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(paidOverTrial()));
        when(planRepository.findById("starter")).thenReturn(Optional.empty());
        when(planRepository.findBySlug("starter")).thenReturn(Optional.of(starterPlan));
        appointmentsThisMonth(50);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 50 consultas por mês");
    }

    @Test
    void paidPlanStillInTrialWindow_allowsBelowThePaidPlanLimit() {
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(paidOverTrial()));
        when(planRepository.findById("starter")).thenReturn(Optional.empty());
        when(planRepository.findBySlug("starter")).thenReturn(Optional.of(starterPlan));
        appointmentsThisMonth(49);

        assertThatCode(() -> guard.ensureCanCreate(professional, scheduledAt)).doesNotThrowAnyException();
    }

    @Test
    void unpaidTrial_stillGetsTheProLimit() {
        Subscription trial = Subscription.builder().planId("free").plan(SubscriptionPlan.FREE)
                .status(SubscriptionStatus.ACTIVE).trialEndsAt(LocalDateTime.now().plusDays(5)).build();
        when(subscriptionRepository.findByUserId("pro-user-1")).thenReturn(Optional.of(trial));
        when(planRepository.findAll()).thenReturn(List.of(proPlan));
        appointmentsThisMonth(200);

        assertThatThrownBy(() -> guard.ensureCanCreate(professional, scheduledAt))
                .isInstanceOf(MonthlyAppointmentLimitExceededException.class)
                .hasMessageContaining("Limite de 200 consultas por mês");
    }
}
