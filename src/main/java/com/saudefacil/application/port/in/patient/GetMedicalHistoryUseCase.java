package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.appointment.MedicalHistoryResponseDTO;

import java.util.Optional;

public interface GetMedicalHistoryUseCase {

    Optional<MedicalHistoryResponseDTO> execute(String appointmentId, String authenticatedUserId);
}
