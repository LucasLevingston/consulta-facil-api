package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.PatientVaccineDTO;

import java.util.List;

public interface ListVaccinesUseCase {

    List<PatientVaccineDTO> execute(String userId);
}
