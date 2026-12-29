package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.api.dto.appointment.SetModalityDTO;

public interface SetAppointmentModalityUseCase {

    AppointmentResponseDTO execute(String appointmentId, String professionalUserId, SetModalityDTO dto);
}
