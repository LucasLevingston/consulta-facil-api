package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

import java.math.BigDecimal;

public interface SetConsultationPriceUseCase {

    ProfessionalResponseDTO execute(String userId, BigDecimal price);
}
