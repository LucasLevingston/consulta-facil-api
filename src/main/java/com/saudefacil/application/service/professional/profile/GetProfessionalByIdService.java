package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.application.port.in.professional.profile.GetProfessionalByIdUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.ProfessionalProfile;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class GetProfessionalByIdService implements GetProfessionalByIdUseCase {

    private final ProfessionalProfileWithCollectionsFinder finder;
    private final ProfessionalProfileMapper mapper;

    @Override
    @Cacheable(value = "professional-profile", key = "#professionalId")
    public ProfessionalResponseDTO execute(String professionalId) {
        log.debug("Fetching professional by ID: {}", professionalId);
        ProfessionalProfile profile = finder.findWithAllCollections(professionalId);
        // A closed account keeps its records, but its public page is gone.
        if (profile.getUser() != null && profile.getUser().getDeletedAt() != null) {
            throw new ResourceNotFoundException("Professional", professionalId);
        }
        return mapper.toResponseDTO(profile);
    }
}
