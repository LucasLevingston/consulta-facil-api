package com.saudefacil.application.port.in.dependent;

import com.saudefacil.api.dto.dependent.DependentResponseDTO;
import com.saudefacil.api.dto.dependent.UpdateDependentDTO;

public interface UpdateDependentUseCase {

    DependentResponseDTO execute(String dependentId, String guardianUserId, UpdateDependentDTO dto);
}
