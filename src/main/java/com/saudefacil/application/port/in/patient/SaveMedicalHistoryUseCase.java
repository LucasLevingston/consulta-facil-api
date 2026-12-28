package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.appointment.MedicalHistoryResponseDTO;
import com.saudefacil.api.dto.appointment.SaveMedicalHistoryDTO;

public interface SaveMedicalHistoryUseCase {

    MedicalHistoryResponseDTO execute(String appointmentId, String userId, SaveMedicalHistoryDTO dto);
}
