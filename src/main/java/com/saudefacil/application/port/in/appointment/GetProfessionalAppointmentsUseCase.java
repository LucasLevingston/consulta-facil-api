package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GetProfessionalAppointmentsUseCase {

    Page<AppointmentResponseDTO> execute(String professionalId, Pageable pageable);
}
