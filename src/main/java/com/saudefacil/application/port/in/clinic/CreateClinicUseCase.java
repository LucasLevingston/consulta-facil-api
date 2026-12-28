package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.clinic.ClinicResponseDTO;
import com.saudefacil.api.dto.clinic.CreateClinicDTO;

public interface CreateClinicUseCase {

    ClinicResponseDTO execute(String userId, CreateClinicDTO dto);
}
