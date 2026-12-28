package com.saudefacil.application.port.in.plan;

import com.saudefacil.api.dto.plan.CreatePlanDTO;
import com.saudefacil.api.dto.plan.PlanResponseDTO;

public interface CreatePlanUseCase {

    PlanResponseDTO execute(CreatePlanDTO dto);
}
