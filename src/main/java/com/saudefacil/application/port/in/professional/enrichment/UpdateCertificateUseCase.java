package com.saudefacil.application.port.in.professional.enrichment;

import com.saudefacil.api.dto.professional.ProfessionalCertificateDTO;
import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;

public interface UpdateCertificateUseCase {

    ProfessionalResponseDTO execute(String userId, String certificateId, ProfessionalCertificateDTO dto);
}
