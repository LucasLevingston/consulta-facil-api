package com.saudefacil.application.port.in.feature;

import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;

import java.util.List;

public interface ListFeaturesUseCase {

    List<FeatureResponseDTO> execute();
}
