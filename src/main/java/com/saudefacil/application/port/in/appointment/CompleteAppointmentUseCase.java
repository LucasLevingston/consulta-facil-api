package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

public interface CompleteAppointmentUseCase {

    AppointmentResponseDTO complete(String appointmentId, String professionalUserId);
}
