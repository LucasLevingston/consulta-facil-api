package com.consultafacil.application.service.subscription;

import com.consultafacil.api.dto.subscription.SubscriptionPlanInfoDTO;
import com.consultafacil.application.port.in.subscription.ListSubscriptionPlansUseCase;
import com.consultafacil.domain.entity.Plan;
import com.consultafacil.domain.enums.BillingPeriod;
import com.consultafacil.domain.port.out.plan.PlanRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/** Monthly plans as registered in the plans table, the same source used by checkout. */
@Service
@RequiredArgsConstructor
public class ListSubscriptionPlansService implements ListSubscriptionPlansUseCase {

    private final PlanRepositoryPort planRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SubscriptionPlanInfoDTO> execute() {
        return planRepository.findAllActiveOrderByDisplayOrder().stream()
                .filter(plan -> plan.getBillingPeriod() == BillingPeriod.MONTHLY)
                .map(this::toInfo)
                .toList();
    }

    private SubscriptionPlanInfoDTO toInfo(Plan plan) {
        return SubscriptionPlanInfoDTO.builder()
                .plan(plan.subscriptionPlan())
                .name(plan.getName())
                .tier(plan.getTier())
                .monthlyPrice(plan.getPrice())
                .features(features(plan))
                .maxAppointmentsPerMonth(plan.getMaxAppointments() != null ? plan.getMaxAppointments() : -1)
                .build();
    }

    private List<String> features(Plan plan) {
        if (plan.getFeatures() == null) return List.of();
        return Arrays.stream(plan.getFeatures().split("[,;]"))
                .map(String::trim)
                .filter(feature -> !feature.isEmpty())
                .toList();
    }
}
