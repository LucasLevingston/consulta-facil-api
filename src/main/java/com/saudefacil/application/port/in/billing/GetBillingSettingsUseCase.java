package com.saudefacil.application.port.in.billing;

import com.saudefacil.api.dto.billing.settings.BillingSettingsResponseDTO;

public interface GetBillingSettingsUseCase {
    BillingSettingsResponseDTO execute();
}
