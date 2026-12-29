package com.saudefacil.application.port.in.plan;

import com.saudefacil.api.dto.plan.PlanResponseDTO;

public interface GetPlanBySlugUseCase {

    PlanResponseDTO execute(String slug);
}
