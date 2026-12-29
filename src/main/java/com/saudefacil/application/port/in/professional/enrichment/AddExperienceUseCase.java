package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalExperienceDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface AddExperienceUseCase {

    ProfessionalResponseDTO execute(String userId, ProfessionalExperienceDTO dto);
}
