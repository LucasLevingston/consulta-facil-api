package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.CompleteAppointmentUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CompleteAppointmentService implements CompleteAppointmentUseCase {
    private final AppointmentRepositoryPort appointmentRepository;
    private final OwnershipValidator ownershipValidator;
    private final AppointmentMapper mapper;

    @Override
    @Transactional
    public AppointmentResponseDTO complete(String appointmentId, String professionalUserId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));
        ownershipValidator.verifyProfessionalOwnership(appointment, professionalUserId);
        appointment.complete();
        return mapper.toResponseDTO(appointmentRepository.save(appointment));
    }
}
