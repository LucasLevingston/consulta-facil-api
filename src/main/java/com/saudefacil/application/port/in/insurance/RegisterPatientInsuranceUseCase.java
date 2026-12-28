package com.saudefacil.application.port.in.insurance;

import com.saudefacil.api.dto.insurance.PatientInsuranceDTO;
import com.saudefacil.api.dto.insurance.RegisterPatientInsuranceRequest;

public interface RegisterPatientInsuranceUseCase {

    PatientInsuranceDTO execute(String patientId, RegisterPatientInsuranceRequest request);
}
