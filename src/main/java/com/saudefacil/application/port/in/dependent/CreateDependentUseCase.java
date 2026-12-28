package com.saudefacil.application.port.in.dependent;

import com.saudefacil.api.dto.dependent.CreateDependentDTO;
import com.saudefacil.api.dto.dependent.DependentResponseDTO;

public interface CreateDependentUseCase {

    DependentResponseDTO execute(String guardianUserId, CreateDependentDTO dto);
}
