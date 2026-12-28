package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.ClinicalNoteResponseDTO;
import com.saudefacil.api.dto.appointment.SaveClinicalNoteDTO;

public interface SaveClinicalNoteUseCase {

    ClinicalNoteResponseDTO execute(String appointmentId, String userId, SaveClinicalNoteDTO dto);
}
