package com.saudefacil.application.port.in.feature;

import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;
import com.saudefacil.api.dto.billing.feature.UpdateFeatureDTO;

public interface UpdateFeatureUseCase {

    FeatureResponseDTO execute(String id, UpdateFeatureDTO dto);
}
