package com.saudefacil.application.port.in.plan;

import com.saudefacil.api.dto.plan.PlanResponseDTO;

import java.util.List;

public interface ListActivePlansUseCase {

    List<PlanResponseDTO> execute();
}
