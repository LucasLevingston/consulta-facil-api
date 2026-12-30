package com.saudefacil.application.service.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalResponseDTO;
import com.saudefacil.domain.entity.ProfessionalProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Public responses (listing, search, nearby, public page): no e-mail or phone. */
@Component
@RequiredArgsConstructor
public class ProfessionalPublicResponseMapper {

    private final ProfessionalProfileMapper ownerMapper;

    public ProfessionalResponseDTO toPublicResponseDTO(ProfessionalProfile profile) {
        return ownerMapper.base(profile).build();
    }
}
