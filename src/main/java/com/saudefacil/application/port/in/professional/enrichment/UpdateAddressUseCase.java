package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdateAddressDTO;

public interface UpdateAddressUseCase {

    ProfessionalResponseDTO execute(String userId, UpdateAddressDTO dto);
}
