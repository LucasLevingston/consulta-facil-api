package com.saudefacil.application.port.in.insurance;

import com.saudefacil.api.dto.insurance.HealthInsurancePlanDTO;

import java.util.List;

public interface ListInsurancePlansUseCase {

    List<HealthInsurancePlanDTO> execute();
}
