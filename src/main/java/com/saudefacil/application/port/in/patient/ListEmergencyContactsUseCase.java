package com.saudefacil.application.port.in.patient;

import com.saudefacil.api.dto.patient.EmergencyContactDTO;

import java.util.List;

public interface ListEmergencyContactsUseCase {

    List<EmergencyContactDTO> execute(String userId);
}
