package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.core.util.PublicCoordinates;
import com.saudefacil.domain.entity.ProfessionalProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Public responses (listing, search, nearby, public page): no e-mail, phone or street-level address
 * (street, ZIP code, number, complement can point to a home). Neighborhood, city and state remain,
 * and coordinates are rounded to 2 decimals.
 */
@Component
@RequiredArgsConstructor
public class ProfessionalPublicResponseMapper {

    private final ProfessionalProfileMapper ownerMapper;

    public ProfessionalResponseDTO toPublicResponseDTO(ProfessionalProfile profile) {
        return ownerMapper.base(profile)
                .address(null)
                .latitude(PublicCoordinates.round(profile.getLatitude()))
                .longitude(PublicCoordinates.round(profile.getLongitude()))
                .zipCode(null)
                .streetNumber(null)
                .complement(null)
                .build();
    }
}
