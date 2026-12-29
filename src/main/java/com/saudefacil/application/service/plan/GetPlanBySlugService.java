package com.saudefacil.application.service.plan;

import com.saudefacil.api.dto.plan.PlanResponseDTO;
import com.saudefacil.application.port.in.plan.GetPlanBySlugUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetPlanBySlugService implements GetPlanBySlugUseCase {

    private final PlanRepositoryPort planRepository;
    private final PlanMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PlanResponseDTO execute(String slug) {
        return planRepository.findBySlug(slug)
                .map(mapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Plan", slug));
    }
}
