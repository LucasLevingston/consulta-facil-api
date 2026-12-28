package com.saudefacil.domain.port.out.professional.enrichment;

import com.saudefacil.domain.entity.ProfessionalEducation;

import java.util.List;
import java.util.Optional;

public interface ProfessionalEducationRepositoryPort {
    ProfessionalEducation save(ProfessionalEducation education);
    List<ProfessionalEducation> findByProfessionalProfileId(String professionalProfileId);
    Optional<ProfessionalEducation> findById(String id);
    void delete(ProfessionalEducation education);
}
