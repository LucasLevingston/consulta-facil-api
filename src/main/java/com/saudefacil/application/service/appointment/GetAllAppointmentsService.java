package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.GetAllAppointmentsUseCase;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetAllAppointmentsService implements GetAllAppointmentsUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final AppointmentMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public Page<AppointmentResponseDTO> execute(Pageable pageable) {
        return appointmentRepository.findAll(pageable).map(mapper::toResponseDTO);
    }
}
