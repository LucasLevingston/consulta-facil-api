package com.consultafacil.application.service.professional.profile;

import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ProfessionalProfileWithCollectionsFinder {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;

    @Transactional(readOnly = true)
    public ProfessionalProfile findWithAllCollections(String profileId) {
        ProfessionalProfile profile = professionalProfileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional", profileId));
        Hibernate.initialize(profile.getClinicMemberships());
        profile.getClinicMemberships().forEach(m -> Hibernate.initialize(m.getClinic()));
        Hibernate.initialize(profile.getEducation());
        Hibernate.initialize(profile.getExperience());
        Hibernate.initialize(profile.getCertificates());
        Hibernate.initialize(profile.getAcceptedPaymentMethods());
        return profile;
    }
}
