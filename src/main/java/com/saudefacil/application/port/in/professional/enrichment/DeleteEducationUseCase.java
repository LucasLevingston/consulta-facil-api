package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface DeleteEducationUseCase {

    ProfessionalResponseDTO execute(String userId, String educationId);
}
