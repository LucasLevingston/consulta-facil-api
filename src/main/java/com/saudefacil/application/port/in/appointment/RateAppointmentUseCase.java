package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.command.RateAppointmentCommand;

public interface RateAppointmentUseCase {

    AppointmentResponseDTO execute(RateAppointmentCommand command);
}
