package com.saudefacil.application.port.in.plan;

import com.saudefacil.api.dto.plan.PlanResponseDTO;
import com.saudefacil.api.dto.plan.UpdatePlanDTO;

public interface UpdatePlanUseCase {

    PlanResponseDTO execute(String id, UpdatePlanDTO dto);
}
