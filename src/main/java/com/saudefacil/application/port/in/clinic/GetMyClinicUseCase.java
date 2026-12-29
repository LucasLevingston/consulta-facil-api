package com.saudefacil.application.port.in.clinic;

import com.saudefacil.api.dto.clinic.ClinicResponseDTO;

import java.util.List;

public interface GetMyClinicUseCase {

    List<ClinicResponseDTO> execute(String userId);
}
