package com.saudefacil.api.dto.dependent;

import com.saudefacil.domain.enums.Gender;
import com.saudefacil.domain.enums.RelationshipType;

import java.time.LocalDate;

public record UpdateDependentDTO(
        String name,
        String cpf,
        LocalDate birthDate,
        Gender gender,
        RelationshipType relationship
) {}
