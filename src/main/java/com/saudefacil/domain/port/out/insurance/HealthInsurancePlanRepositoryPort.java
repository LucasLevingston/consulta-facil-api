package com.saudefacil.domain.port.out.insurance;

import com.saudefacil.domain.entity.HealthInsurancePlan;

import java.util.List;
import java.util.Optional;

public interface HealthInsurancePlanRepositoryPort {

    List<HealthInsurancePlan> findAllActive();

    Optional<HealthInsurancePlan> findById(String id);
}
