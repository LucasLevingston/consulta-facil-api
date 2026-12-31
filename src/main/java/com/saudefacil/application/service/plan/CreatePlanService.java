package com.saudefacil.application.service.plan;

import com.saudefacil.api.dto.plan.CreatePlanDTO;
import com.saudefacil.api.dto.plan.PlanResponseDTO;
import com.saudefacil.application.port.in.plan.CreatePlanUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.enums.PlanStatus;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreatePlanService implements CreatePlanUseCase {

    private final PlanRepositoryPort planRepository;
    private final PlanMapper mapper;

    @Override
    @Transactional
    public PlanResponseDTO execute(CreatePlanDTO dto) {
        if (!Plan.isKnownTier(dto.getTier())) {
            throw new BadRequestException("Tier inválido: '" + dto.getTier()
                    + "'. Use FREE, STARTER, PRO ou CLINIC.");
        }
        String featuresStr = dto.getFeatures() != null
                ? String.join(",", dto.getFeatures())
                : null;

        Plan plan = Plan.builder()
                .slug(dto.getSlug().trim().toLowerCase())
                .name(dto.getName())
                .description(dto.getDescription())
                .tier(dto.getTier().trim().toUpperCase())
                .billingPeriod(dto.getBillingPeriod())
                .price(dto.getPrice())
                .frequency(dto.getFrequency() > 0 ? dto.getFrequency() : 1)
                .frequencyType(dto.getFrequencyType() != null ? dto.getFrequencyType() : "months")
                .features(featuresStr)
                .maxAppointments(dto.getMaxAppointments())
                .status(PlanStatus.ACTIVE)
                .displayOrder(dto.getDisplayOrder())
                .build();

        return mapper.toDTO(planRepository.save(plan));
    }
}
