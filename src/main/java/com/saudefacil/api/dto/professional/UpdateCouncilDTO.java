package com.saudefacil.api.dto.professional;

import com.saudefacil.domain.enums.CouncilType;
import jakarta.validation.constraints.Size;

public record UpdateCouncilDTO(
        CouncilType councilType,
        @Size(max = 2) String councilState
) {}
