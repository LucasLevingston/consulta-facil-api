package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

public interface GetAppointmentByIdUseCase {

    AppointmentResponseDTO execute(String appointmentId, String authenticatedUserId);
}
