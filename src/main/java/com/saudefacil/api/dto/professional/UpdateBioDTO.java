package com.saudefacil.api.dto.professional;

import jakarta.validation.constraints.Size;

public record UpdateBioDTO(
        @Size(max = 1000, message = "A bio não pode ultrapassar 1000 caracteres")
        String bio
) {}
