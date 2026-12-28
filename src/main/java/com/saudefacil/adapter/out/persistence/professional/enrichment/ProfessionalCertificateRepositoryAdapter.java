package com.saudefacil.adapter.out.persistence.professional.enrichment;

import com.saudefacil.domain.entity.ProfessionalCertificate;
import com.saudefacil.domain.port.out.professional.enrichment.ProfessionalCertificateRepositoryPort;
import com.saudefacil.domain.repository.professional.enrichment.ProfessionalCertificateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProfessionalCertificateRepositoryAdapter implements ProfessionalCertificateRepositoryPort {

    private final ProfessionalCertificateRepository repository;

    @Override
    public ProfessionalCertificate save(ProfessionalCertificate certificate) {
        return repository.save(certificate);
    }

    @Override
    public List<ProfessionalCertificate> findByProfessionalProfileId(String professionalProfileId) {
        return repository.findByProfessionalProfileId(professionalProfileId);
    }

    @Override
    public Optional<ProfessionalCertificate> findById(String id) {
        return repository.findById(id);
    }

    @Override
    public void delete(ProfessionalCertificate certificate) {
        repository.delete(certificate);
    }
}
