package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalEducationDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface UpdateEducationUseCase {

    ProfessionalResponseDTO execute(String userId, String educationId, ProfessionalEducationDTO dto);
}
