package com.saudefacil.application.port.in.feature;

import com.saudefacil.api.dto.billing.feature.CreateFeatureDTO;
import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;

public interface CreateFeatureUseCase {

    FeatureResponseDTO execute(CreateFeatureDTO dto);
}
