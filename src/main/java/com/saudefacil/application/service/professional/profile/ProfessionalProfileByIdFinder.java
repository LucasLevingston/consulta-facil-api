package com.saudefacil.application.service.professional.profile;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProfessionalProfileByIdFinder {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;

    public ProfessionalProfile findOrThrow(String profileId) {
        return professionalProfileRepository.findById(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional profile", profileId));
    }
}
