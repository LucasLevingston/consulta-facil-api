package com.saudefacil.application.port.in.insurance;

public interface RemoveProfessionalInsuranceUseCase {

    void execute(String professionalId, String planId);
}
