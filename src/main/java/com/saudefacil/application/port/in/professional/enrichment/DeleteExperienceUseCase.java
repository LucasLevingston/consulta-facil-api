package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface DeleteExperienceUseCase {

    ProfessionalResponseDTO execute(String userId, String experienceId);
}
