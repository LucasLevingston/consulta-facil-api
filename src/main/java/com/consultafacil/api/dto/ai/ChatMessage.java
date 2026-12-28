package com.consultafacil.api.dto.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// content may be empty: the site keeps an empty assistant turn in the history when a reply stream fails.
public record ChatMessage(@NotBlank String role, @NotNull String content) {}
