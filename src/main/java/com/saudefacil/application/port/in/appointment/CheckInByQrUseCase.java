package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

public interface CheckInByQrUseCase {

    AppointmentResponseDTO execute(String token, String userId, String role);
}
