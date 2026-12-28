package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdateCouncilDTO;

public interface UpdateCouncilUseCase {

    ProfessionalResponseDTO execute(String userId, UpdateCouncilDTO dto);
}
