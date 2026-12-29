package com.saudefacil.domain.repository.plan;

import com.saudefacil.domain.entity.PlanFeature;
import com.saudefacil.domain.entity.PlanFeatureId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlanFeatureRepository extends JpaRepository<PlanFeature, PlanFeatureId> {
    List<PlanFeature> findByIdPlanId(String planId);
    void deleteByIdPlanId(String planId);
}
