package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.command.RescheduleAppointmentCommand;

public interface RescheduleAppointmentUseCase {

    AppointmentResponseDTO execute(RescheduleAppointmentCommand command);
}
