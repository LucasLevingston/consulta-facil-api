package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;

import java.util.List;

public interface GetQueueUseCase {

    List<AppointmentResponseDTO> execute(String userId, String role);
}
