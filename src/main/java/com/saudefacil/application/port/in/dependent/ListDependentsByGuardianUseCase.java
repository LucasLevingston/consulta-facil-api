package com.saudefacil.application.port.in.dependent;

import com.saudefacil.api.dto.dependent.DependentResponseDTO;

import java.util.List;

public interface ListDependentsByGuardianUseCase {

    List<DependentResponseDTO> execute(String guardianUserId);
}
