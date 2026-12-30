package com.saudefacil.application.service.subscription;

import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.Subscription;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.SubscriptionStatus;
import com.saudefacil.domain.exception.MonthlyAppointmentLimitExceededException;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Optional;

/**
 * Blocks new appointments of a professional once the monthly limit of the plan that applies
 * (plans.max_appointments; NULL = unlimited) is reached. Existing appointments are never changed.
 * Canceled appointments do not count. Without an entitled subscription the FREE plan applies,
 * as GetEffectivePlanService does.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfessionalMonthlyAppointmentLimitGuard {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final PlanRepositoryPort planRepository;
    private final AppointmentRepositoryPort appointmentRepository;

    public void ensureCanCreate(ProfessionalProfile professional, LocalDateTime scheduledAt) {
        ensureWithinLimit(professional, scheduledAt, null);
    }

    /**
     * A move inside the same month does not raise that month's count, so it is never blocked.
     * A move into another month counts the appointments already booked there, never the moved one.
     */
    public void ensureCanReschedule(ProfessionalProfile professional, Appointment appointment,
                                    LocalDateTime newScheduledAt) {
        if (appointment.getScheduledAt() != null
                && YearMonth.from(appointment.getScheduledAt()).equals(YearMonth.from(newScheduledAt))) {
            return;
        }
        ensureWithinLimit(professional, newScheduledAt, appointment.getId());
    }

    private void ensureWithinLimit(ProfessionalProfile professional, LocalDateTime scheduledAt,
                                   String ignoredAppointmentId) {
        Integer limit = monthlyLimit(professional.getUser().getId());
        if (limit == null) {
            return;
        }
        YearMonth month = YearMonth.from(scheduledAt);
        long used = appointmentRepository.findByProfessionalIdAndScheduledAtBetween(
                        professional.getId(), month.atDay(1).atStartOfDay(), month.atEndOfMonth().atTime(LocalTime.MAX))
                .stream()
                .filter(appointment -> appointment.getStatus() != AppointmentStatus.CANCELED)
                .filter(appointment -> ignoredAppointmentId == null
                        || !ignoredAppointmentId.equals(appointment.getId()))
                .count();
        if (used >= limit) {
            throw new MonthlyAppointmentLimitExceededException(limit);
        }
    }

    /** The plan's monthly appointment limit, or null when that plan has none. */
    private Integer monthlyLimit(String userId) {
        Optional<Subscription> subscription = subscriptionRepository.findByUserId(userId);
        // The free trial grants the PRO plan, although the stored plan is still the free one.
        if (subscription.isPresent() && inTrial(subscription.get())) {
            return limitOfTier("PRO");
        }
        if (subscription.isPresent() && subscription.get().getStatus() == SubscriptionStatus.ACTIVE) {
            String planId = subscription.get().getPlanId();
            // Subscriptions store either the plan id or its slug.
            Optional<Plan> plan = planId == null
                    ? Optional.empty()
                    : planRepository.findById(planId).or(() -> planRepository.findBySlug(planId));
            if (plan.isPresent()) {
                return plan.get().getMaxAppointments();
            }
            // An unknown plan must not leave the professional without a limit: the FREE limit applies.
            log.warn("[Subscription] Plan {} of active subscription not found; applying FREE plan limit", planId);
            return limitOfTier("FREE");
        }
        return limitOfTier("FREE");
    }

    private Integer limitOfTier(String tier) {
        return planRepository.findAll().stream()
                .filter(plan -> tier.equalsIgnoreCase(plan.getTier()))
                .findFirst()
                .map(Plan::getMaxAppointments)
                .orElse(null);
    }

    private boolean inTrial(Subscription subscription) {
        return subscription.getTrialEndsAt() != null
                && subscription.getTrialEndsAt().isAfter(LocalDateTime.now());
    }
}
