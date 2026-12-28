package com.saudefacil.application.service.feature;

import com.saudefacil.api.dto.billing.feature.FeatureResponseDTO;
import com.saudefacil.domain.entity.Feature;
import org.springframework.stereotype.Component;

@Component
public class FeatureMapper {

    public FeatureResponseDTO toDTO(Feature f) {
        return FeatureResponseDTO.builder()
                .id(f.getId())
                .key(f.getKey())
                .name(f.getName())
                .description(f.getDescription())
                .createdAt(f.getCreatedAt())
                .build();
    }
}
