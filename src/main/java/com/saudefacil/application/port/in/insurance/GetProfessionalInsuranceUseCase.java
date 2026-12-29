package com.saudefacil.application.port.in.insurance;

import com.saudefacil.api.dto.insurance.ProfessionalInsuranceDTO;

import java.util.List;

public interface GetProfessionalInsuranceUseCase {

    List<ProfessionalInsuranceDTO> execute(String professionalId);
}
