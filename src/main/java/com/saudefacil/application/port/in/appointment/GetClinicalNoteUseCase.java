package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.ClinicalNoteResponseDTO;

import java.util.Optional;

public interface GetClinicalNoteUseCase {

    Optional<ClinicalNoteResponseDTO> execute(String appointmentId, String authenticatedUserId);
}
