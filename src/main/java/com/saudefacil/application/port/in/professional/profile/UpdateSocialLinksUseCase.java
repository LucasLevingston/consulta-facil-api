package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdateSocialLinksDTO;

public interface UpdateSocialLinksUseCase {

    ProfessionalResponseDTO execute(String userId, UpdateSocialLinksDTO dto);
}
