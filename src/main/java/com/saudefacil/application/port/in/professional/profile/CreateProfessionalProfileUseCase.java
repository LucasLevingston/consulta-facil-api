package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.CreateProfessionalDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface CreateProfessionalProfileUseCase {

    ProfessionalResponseDTO execute(String userId, CreateProfessionalDTO dto);
}
