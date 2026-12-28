package com.saudefacil.application.service.feature;

import com.saudefacil.application.port.in.feature.DeleteFeatureUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.port.out.feature.FeatureRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DeleteFeatureService implements DeleteFeatureUseCase {

    private final FeatureRepositoryPort featureRepository;

    @Override
    @Transactional
    public void execute(String id) {
        if (!featureRepository.findById(id).isPresent()) {
            throw new ResourceNotFoundException("Feature", id);
        }
        featureRepository.deleteById(id);
    }
}
