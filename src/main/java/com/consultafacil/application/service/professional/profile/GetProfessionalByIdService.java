package com.consultafacil.application.service.professional.profile;

import com.consultafacil.api.dto.professional.ProfessionalResponseDTO;
import com.consultafacil.application.port.in.professional.profile.GetProfessionalByIdUseCase;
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
        return mapper.toResponseDTO(finder.findWithAllCollections(professionalId));
    }
}
