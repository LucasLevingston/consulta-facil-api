package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.api.dto.professional.UpdatePaymentSettingsDTO;

public interface UpdatePaymentSettingsUseCase {

    ProfessionalResponseDTO execute(String userId, UpdatePaymentSettingsDTO dto);
}
