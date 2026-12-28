package com.saudefacil.adapter.out.persistence.plan;

import com.saudefacil.domain.entity.Plan;
import com.saudefacil.domain.enums.PlanStatus;
import com.saudefacil.domain.port.out.plan.PlanRepositoryPort;
import com.saudefacil.domain.repository.plan.PlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PlanRepositoryAdapter implements PlanRepositoryPort {

    private final PlanRepository planRepository;

    @Override
    public Plan save(Plan plan) {
        return planRepository.save(plan);
    }

    @Override
    public Optional<Plan> findById(String id) {
        return planRepository.findById(id);
    }

    @Override
    public Optional<Plan> findBySlug(String slug) {
        return planRepository.findBySlug(slug);
    }

    @Override
    public List<Plan> findAll() {
        return planRepository.findAll();
    }

    @Override
    public List<Plan> findAllActiveOrderByDisplayOrder() {
        return planRepository.findAllByStatusOrderByDisplayOrderAsc(PlanStatus.ACTIVE);
    }
}
