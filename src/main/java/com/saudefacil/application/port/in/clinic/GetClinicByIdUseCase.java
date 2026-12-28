package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.clinic.ClinicResponseDTO;

public interface GetClinicByIdUseCase {

    ClinicResponseDTO execute(String clinicId);
}
