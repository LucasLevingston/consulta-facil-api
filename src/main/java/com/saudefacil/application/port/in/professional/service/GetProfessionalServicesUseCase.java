package com.saudefacil.application.port.in.professional.service;

import com.saudefacil.api.dto.professionalservice.ProfessionalServiceResponseDTO;

import java.util.List;

public interface GetProfessionalServicesUseCase {

    List<ProfessionalServiceResponseDTO> execute(String professionalId);
}
