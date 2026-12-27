package com.consultafacil.application.port.in.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;

public interface CheckInByStaffUseCase {

    AppointmentResponseDTO execute(String appointmentId, String userId, String role);
}
