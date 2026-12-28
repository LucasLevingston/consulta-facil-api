package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdateBioDTO;

public interface UpdateBioUseCase {

    ProfessionalResponseDTO execute(String userId, UpdateBioDTO dto);
}
