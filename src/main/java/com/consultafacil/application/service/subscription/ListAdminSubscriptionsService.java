package com.consultafacil.application.service.subscription;

import com.consultafacil.api.dto.subscription.AdminSubscriptionResponseDTO;
import com.consultafacil.application.port.in.subscription.ListAdminSubscriptionsUseCase;
import com.consultafacil.domain.entity.Plan;
import com.consultafacil.domain.entity.Subscription;
import com.consultafacil.domain.port.out.plan.PlanRepositoryPort;
import com.consultafacil.domain.port.out.subscription.SubscriptionRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ListAdminSubscriptionsService implements ListAdminSubscriptionsUseCase {

    private final SubscriptionRepositoryPort subscriptionRepository;
    private final PlanRepositoryPort planRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AdminSubscriptionResponseDTO> execute() {
        List<Subscription> subscriptions = subscriptionRepository.findAll();

        List<Plan> plans = planRepository.findAll();
        Map<String, String> planNames = plans.stream()
                .collect(Collectors.toMap(Plan::getSlug, Plan::getName, (a, b) -> a));
        Map<String, String> planNamesById = plans.stream()
                .collect(Collectors.toMap(Plan::getId, Plan::getName, (a, b) -> a));

        return subscriptions.stream()
                .map(s -> toDTO(s, planNames, planNamesById))
                .toList();
    }

    private AdminSubscriptionResponseDTO toDTO(Subscription s, Map<String, String> planNames, Map<String, String> planNamesById) {
        Long trialDaysRemaining = null;
        if (s.getTrialEndsAt() != null && s.getTrialEndsAt().isAfter(LocalDateTime.now())) {
            trialDaysRemaining = ChronoUnit.DAYS.between(LocalDateTime.now(), s.getTrialEndsAt());
        }

        String ownerType = s.getUser() != null && s.getUser().getRole() != null
                ? s.getUser().getRole().name()
                : "PROFESSIONAL";

        return AdminSubscriptionResponseDTO.builder()
                .id(s.getId())
                .userId(s.getUser() != null ? s.getUser().getId() : null)
                .userEmail(s.getUser() != null ? s.getUser().getEmail() : null)
                .planId(s.getPlanId())
                .planName(planNames.containsKey(s.getPlanId())
                        ? planNames.get(s.getPlanId())
                        : planNamesById.getOrDefault(s.getPlanId(), s.getPlan().name()))
                .plan(s.getPlan())
                .status(s.getStatus())
                .expiresAt(s.getExpiresAt())
                .trialDaysRemaining(trialDaysRemaining)
                .cancelAtPeriodEnd(s.isCancelAtPeriodEnd())
                .createdAt(s.getCreatedAt())
                .ownerType(ownerType)
                .build();
    }
}
