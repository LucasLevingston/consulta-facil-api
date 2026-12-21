package com.consultafacil.api.dto.ai;

import jakarta.validation.constraints.NotBlank;

public record VoiceBookingRequestDTO(
    @NotBlank(message = "transcript não pode estar em branco")
    String transcript) {}
