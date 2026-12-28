package com.saudefacil.adapter.out.persistence.professional.service;

import com.saudefacil.domain.entity.ProfessionalService;
import com.saudefacil.domain.port.out.professional.service.ProfessionalServiceRepositoryPort;
import com.saudefacil.domain.repository.professional.service.ProfessionalServiceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProfessionalServiceRepositoryAdapter implements ProfessionalServiceRepositoryPort {

    private final ProfessionalServiceRepository professionalServiceRepository;

    @Override
    public ProfessionalService save(ProfessionalService service) {
        return professionalServiceRepository.save(service);
    }

    @Override
    public Optional<ProfessionalService> findById(String id) {
        return professionalServiceRepository.findById(id);
    }

    @Override
    public List<ProfessionalService> findByProfessionalIdAndActiveTrue(String professionalId) {
        return professionalServiceRepository.findByProfessionalIdAndActiveTrue(professionalId);
    }
}
