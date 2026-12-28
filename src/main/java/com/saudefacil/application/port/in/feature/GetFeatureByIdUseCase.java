package com.saudefacil.application.port.in.feature;

import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;

public interface GetFeatureByIdUseCase {

    FeatureResponseDTO execute(String id);
}
