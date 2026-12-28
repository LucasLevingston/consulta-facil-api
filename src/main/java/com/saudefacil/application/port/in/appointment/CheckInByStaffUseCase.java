package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

public interface CheckInByStaffUseCase {

    AppointmentResponseDTO execute(String appointmentId, String userId, String role);
}
