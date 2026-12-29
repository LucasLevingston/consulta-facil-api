package com.saudefacil.application.port.in.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.domain.enums.AppointmentSource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface GetProfessionalAppointmentsBySourceUseCase {

    Page<AppointmentResponseDTO> execute(String professionalId, AppointmentSource source, Pageable pageable);
}
