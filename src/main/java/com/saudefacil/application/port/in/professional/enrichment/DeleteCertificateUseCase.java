package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface DeleteCertificateUseCase {

    ProfessionalResponseDTO execute(String userId, String certificateId);
}
