package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.application.port.in.appointment.CancelAppointmentUseCase;
import com.saudefacil.application.port.in.command.CancelAppointmentCommand;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.core.security.OwnershipValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CancelAppointmentService implements CancelAppointmentUseCase {
    private final AppointmentRepositoryPort appointmentRepository;
    private final AppointmentNotificationPort appointmentNotification;
    private final OwnershipValidator ownershipValidator;
    private final BusinessMetrics businessMetrics;
    private final AppointmentMapper mapper;

    @Override
    @Transactional
    public AppointmentResponseDTO execute(CancelAppointmentCommand command) {
        Appointment appointment = appointmentRepository.findById(command.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", command.appointmentId()));
        ownershipValidator.verifyAppointmentAccess(appointment, command.authenticatedUserId());
        appointment.cancel(command.cancellationReason());
        Appointment updated = appointmentRepository.save(appointment);
        appointmentNotification.notifyCanceled(updated);
        businessMetrics.recordAppointmentCanceled();
        return mapper.toResponseDTO(updated);
    }
}
