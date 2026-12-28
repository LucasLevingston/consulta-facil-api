package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.command.ScheduleAppointmentCommand;

public interface ScheduleAppointmentUseCase {

    AppointmentResponseDTO execute(ScheduleAppointmentCommand command);
}
