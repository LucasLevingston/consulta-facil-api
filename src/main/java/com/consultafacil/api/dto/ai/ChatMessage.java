package com.consultafacil.api.dto.ai;

import jakarta.validation.constraints.NotBlank;

public record ChatMessage(@NotBlank String role, @NotBlank String content) {}
