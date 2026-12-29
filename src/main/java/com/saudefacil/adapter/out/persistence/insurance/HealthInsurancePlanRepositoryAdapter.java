package com.saudefacil.adapter.out.persistence.insurance;

import com.saudefacil.domain.entity.HealthInsurancePlan;
import com.saudefacil.domain.port.out.insurance.HealthInsurancePlanRepositoryPort;
import com.saudefacil.domain.repository.insurance.HealthInsurancePlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class HealthInsurancePlanRepositoryAdapter implements HealthInsurancePlanRepositoryPort {

    private final HealthInsurancePlanRepository repository;

    @Override
    public List<HealthInsurancePlan> findAllActive() {
        return repository.findByActiveTrueOrderByName();
    }

    @Override
    public Optional<HealthInsurancePlan> findById(String id) {
        return repository.findById(id);
    }
}
