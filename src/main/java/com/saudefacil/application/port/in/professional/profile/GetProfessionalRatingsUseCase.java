package com.saudefacil.application.port.in.professional.profile;

import com.saudefacil.api.dto.professional.ProfessionalRatingDTO;

public interface GetProfessionalRatingsUseCase {

    ProfessionalRatingDTO execute(String professionalId);
}
