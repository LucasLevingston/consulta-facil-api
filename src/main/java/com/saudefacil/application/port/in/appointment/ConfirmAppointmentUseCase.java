package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

public interface ConfirmAppointmentUseCase {

    AppointmentResponseDTO confirm(String appointmentId, String professionalUserId);
}
