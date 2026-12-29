package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface GetProfessionalByIdUseCase {

    ProfessionalResponseDTO execute(String professionalId);
}
