package com.saudefacil.adapter.out.persistence.feature;

import com.saudefacil.domain.entity.Feature;
import com.saudefacil.domain.port.out.feature.FeatureRepositoryPort;
import com.saudefacil.domain.repository.feature.FeatureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class FeatureRepositoryAdapter implements FeatureRepositoryPort {

    private final FeatureRepository featureRepository;

    @Override
    public Feature save(Feature feature) { return featureRepository.save(feature); }

    @Override
    public Optional<Feature> findById(String id) { return featureRepository.findById(id); }

    @Override
    public Optional<Feature> findByKey(String key) { return featureRepository.findByKey(key); }

    @Override
    public List<Feature> findAll() { return featureRepository.findAll(); }

    @Override
    public void deleteById(String id) { featureRepository.deleteById(id); }

    @Override
    public boolean existsByKey(String key) { return featureRepository.existsByKey(key); }
}
