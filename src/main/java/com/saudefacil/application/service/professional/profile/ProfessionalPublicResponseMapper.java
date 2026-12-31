package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Public responses (listing, search, nearby, public page): no e-mail or phone, and no street-level
 * address (ZIP code, street number, complement can point to a home). City and state remain.
 */
@Component
@RequiredArgsConstructor
public class ProfessionalPublicResponseMapper {

    private final ProfessionalProfileMapper ownerMapper;

    public ProfessionalResponseDTO toPublicResponseDTO(ProfessionalProfile profile) {
        return ownerMapper.base(profile)
                .zipCode(null)
                .streetNumber(null)
                .complement(null)
                .build();
    }
}
