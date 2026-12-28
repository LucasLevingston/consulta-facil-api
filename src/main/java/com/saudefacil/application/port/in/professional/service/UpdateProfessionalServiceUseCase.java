package com.saudefacil.application.port.in.professional.service;

import com.saudefacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;
import com.saudefacil.api.dto.professionalservice.UpdateProfessionalServiceDTO;

public interface UpdateProfessionalServiceUseCase {

    ProfessionalServiceResponseDTO execute(String serviceId, String userId, UpdateProfessionalServiceDTO dto);
}
