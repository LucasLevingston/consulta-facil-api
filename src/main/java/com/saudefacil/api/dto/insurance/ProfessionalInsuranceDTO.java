package com.saudefacil.api.dto.insurance;

public record ProfessionalInsuranceDTO(
        HealthInsurancePlanDTO plan,
        String notes
) {}
