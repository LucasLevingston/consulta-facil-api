package com.saudefacil.adapter.out.persistence.plan;

import com.saudefacil.domain.entity.PlanFeature;
import com.saudefacil.domain.port.out.plan.PlanFeatureRepositoryPort;
import com.saudefacil.domain.repository.plan.PlanFeatureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PlanFeatureRepositoryAdapter implements PlanFeatureRepositoryPort {

    private final PlanFeatureRepository planFeatureRepository;

    @Override
    public PlanFeature save(PlanFeature planFeature) { return planFeatureRepository.save(planFeature); }

    @Override
    public List<PlanFeature> findByPlanId(String planId) { return planFeatureRepository.findByIdPlanId(planId); }

    @Override
    public void deleteByPlanId(String planId) { planFeatureRepository.deleteByIdPlanId(planId); }
}
