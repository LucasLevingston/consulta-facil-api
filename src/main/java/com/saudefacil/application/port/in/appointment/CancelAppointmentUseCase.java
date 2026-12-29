package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.command.CancelAppointmentCommand;

public interface CancelAppointmentUseCase {

    AppointmentResponseDTO execute(CancelAppointmentCommand command);
}
