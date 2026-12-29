package com.saudefacil.application.port.in.insurance;

import com.saudefacil.api.dto.insurance.AddProfessionalInsuranceRequest;

public interface AddProfessionalInsuranceUseCase {

    void execute(String professionalId, AddProfessionalInsuranceRequest request);
}
