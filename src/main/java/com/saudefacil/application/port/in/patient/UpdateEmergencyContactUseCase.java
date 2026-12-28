package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;

public interface UpdateEmergencyContactUseCase {

    EmergencyContactDTO execute(String userId, String contactId, EmergencyContactDTO dto);
}
