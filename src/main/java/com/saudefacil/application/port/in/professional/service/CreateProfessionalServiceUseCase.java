package com.saudefacil.application.port.in.professional.service;

import com.saudefacil.api.dto.professionalservice.CreateProfessionalServiceDTO;
import com.saudefacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;

public interface CreateProfessionalServiceUseCase {

    ProfessionalServiceResponseDTO execute(String userId, CreateProfessionalServiceDTO dto);
}
