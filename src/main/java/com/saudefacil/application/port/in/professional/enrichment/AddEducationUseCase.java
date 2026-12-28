package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalEducationDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface AddEducationUseCase {

    ProfessionalResponseDTO execute(String userId, ProfessionalEducationDTO dto);
}
