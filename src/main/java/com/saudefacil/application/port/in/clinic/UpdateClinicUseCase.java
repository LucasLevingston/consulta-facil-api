package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.clinic.ClinicResponseDTO;
import com.saudefacil.api.dto.clinic.CreateClinicDTO;

public interface UpdateClinicUseCase {

    ClinicResponseDTO execute(String clinicId, String userId, CreateClinicDTO dto);
}
