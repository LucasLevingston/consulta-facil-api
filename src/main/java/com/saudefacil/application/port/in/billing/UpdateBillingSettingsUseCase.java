package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.settings.BillingSettingsResponseDTO;
import com.saudefacil.api.dto.billing.settings.UpdateBillingSettingsDTO;

public interface UpdateBillingSettingsUseCase {
    BillingSettingsResponseDTO execute(UpdateBillingSettingsDTO dto);
}
