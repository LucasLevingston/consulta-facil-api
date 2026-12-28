package com.saudefacil.application.service.feature;

import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;
import com.saudefacil.api.dto.billing.feature.UpdateFeatureDTO;
import com.saudefacil.application.port.in.feature.UpdateFeatureUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Feature;
import com.saudefacil.domain.port.out.feature.FeatureRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateFeatureService implements UpdateFeatureUseCase {

    private final FeatureRepositoryPort featureRepository;
    private final FeatureMapper mapper;

    @Override
    @Transactional
    public FeatureResponseDTO execute(String id, UpdateFeatureDTO dto) {
        Feature feature = featureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Feature", id));
        if (dto.getName() != null) feature.setName(dto.getName());
        if (dto.getDescription() != null) feature.setDescription(dto.getDescription());
        return mapper.toDTO(featureRepository.save(feature));
    }
}
