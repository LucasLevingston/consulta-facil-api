package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;

public interface AddEmergencyContactUseCase {

    EmergencyContactDTO execute(String userId, EmergencyContactDTO dto);
}
