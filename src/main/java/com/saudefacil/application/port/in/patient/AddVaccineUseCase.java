package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.PatientVaccineDTO;

public interface AddVaccineUseCase {

    PatientVaccineDTO execute(String userId, PatientVaccineDTO dto);
}
