package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalExperienceDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface UpdateExperienceUseCase {

    ProfessionalResponseDTO execute(String userId, String experienceId, ProfessionalExperienceDTO dto);
}
