package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface GetProfessionalByUserIdUseCase {

    ProfessionalResponseDTO execute(String userId);
}
