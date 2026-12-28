package com.saudefacil.application.service.professional.profile;

import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProfessionalProfileByUserIdFinder {

    private final ProfessionalProfileRepositoryPort professionalProfileRepository;

    public ProfessionalProfile findOrThrow(String userId) {
        return professionalProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Professional profile", userId));
    }
}
