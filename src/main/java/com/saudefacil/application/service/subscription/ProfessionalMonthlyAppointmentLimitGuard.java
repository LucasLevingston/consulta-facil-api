package com.saudefacil.application.service.subscription;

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
@Service
@RequiredArgsConstructor
public class ProfessionalMonthlyAppointmentLimitGuard {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final PlanRepositoryPort planRepository;
    private final AppointmentRepositoryPort appointmentRepository;

    public void ensureCanCreate(ProfessionalProfile professional, LocalDateTime scheduledAt) {
        Integer limit = monthlyLimit(professional.getUser().getId());
        if (limit == null) {
            return;
        }
        YearMonth month = YearMonth.from(scheduledAt);
        long used = appointmentRepository.findByProfessionalIdAndScheduledAtBetween(
                        professional.getId(), month.atDay(1).atStartOfDay(), month.atEndOfMonth().atTime(LocalTime.MAX))
                .stream()
                .filter(appointment -> appointment.getStatus() != AppointmentStatus.CANCELED)
                .count();
        if (used >= limit) {
            throw new MonthlyAppointmentLimitExceededException(limit);
        }
    }

    /** The plan's monthly appointment limit, or null when that plan has none. */
    private Integer monthlyLimit(String userId) {
        Optional<Subscription> subscription = subscriptionRepository.findByUserId(userId);
        if (subscription.isPresent() && isEntitled(subscription.get())) {
            return planRepository.findById(subscription.get().getPlanId())
                    .map(Plan::getMaxAppointments)
                    .orElse(null);
        }
        return planRepository.findAll().stream()
                .filter(plan -> "FREE".equalsIgnoreCase(plan.getTier()))
                .findFirst()
                .map(Plan::getMaxAppointments)
                .orElse(null);
    }

    private boolean isEntitled(Subscription subscription) {
        boolean inTrial = subscription.getTrialEndsAt() != null
                && subscription.getTrialEndsAt().isAfter(LocalDateTime.now());
        return inTrial || subscription.getStatus() == SubscriptionStatus.ACTIVE;
    }
}
