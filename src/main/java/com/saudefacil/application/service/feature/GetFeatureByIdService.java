package com.saudefacil.application.service.feature;

import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;
import com.saudefacil.application.port.in.feature.GetFeatureByIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.feature.FeatureRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetFeatureByIdService implements GetFeatureByIdUseCase {

    private final FeatureRepositoryPort featureRepository;
    private final FeatureMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public FeatureResponseDTO execute(String id) {
        return featureRepository.findById(id)
                .map(mapper::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Feature", id));
    }
}
