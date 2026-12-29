package com.saudefacil.application.service.appointment;

import com.saudefacil.application.port.in.appointment.DeleteAppointmentUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class DeleteAppointmentService implements DeleteAppointmentUseCase {
    private final AppointmentRepositoryPort appointmentRepository;

    @Override
    @Transactional
    public void delete(String appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        appointment.archive(LocalDateTime.now());
        appointmentRepository.save(appointment);
    }
}
