package com.consultafacil.api.dto.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record AnamnesisExtractRequestDTO(
    @NotNull(message = "messages não pode ser nulo")
    @NotEmpty(message = "messages não pode estar vazio")
    List<@NotNull @Valid ChatMessage> messages) {}
