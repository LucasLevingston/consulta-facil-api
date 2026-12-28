package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

public interface GenerateMeetLinkUseCase {

    AppointmentResponseDTO execute(String appointmentId, String professionalUserId);
}
