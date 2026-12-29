package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.CreateWalkInAppointmentDTO;
import com.saudefacil.api.dto.appointment.WalkInAppointmentResponseDTO;

public interface WalkInAppointmentUseCase {
    WalkInAppointmentResponseDTO create(String authenticatedUserId, CreateWalkInAppointmentDTO dto);
}
