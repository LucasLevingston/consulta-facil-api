package com.saudefacil.api.dto.dependent;

import com.saudefacil.domain.enums.Gender;
import com.saudefacil.domain.enums.RelationshipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateDependentDTO(
        @NotBlank String name,
        String cpf,
        LocalDate birthDate,
        Gender gender,
        @NotNull RelationshipType relationship
) {}
