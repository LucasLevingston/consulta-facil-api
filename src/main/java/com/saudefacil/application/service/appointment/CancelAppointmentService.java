package com.saudefacil.application.service.appointment;

import com.saudefacil.domain.enums.ProcedureRequestStatus;
import com.saudefacil.domain.port.out.procedurerequest.ProcedureRequestRepositoryPort;
import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.application.port.in.appointment.CancelAppointmentUseCase;
import com.saudefacil.application.port.in.command.CancelAppointmentCommand;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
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
    private final ProcedureRequestRepositoryPort procedureRequestRepository;

    @Override
    @Transactional
    public AppointmentResponseDTO execute(CancelAppointmentCommand command) {
        Appointment appointment = appointmentRepository.findById(command.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", command.appointmentId()));
        ownershipValidator.verifyAppointmentAccess(appointment, command.authenticatedUserId());
        appointment.cancel(command.cancellationReason());
        Appointment updated = appointmentRepository.save(appointment);
        releaseProcedureRequest(updated.getId());
        appointmentNotification.notifyCanceled(updated);
        if (updated.getPaymentStatus() == AppointmentPaymentStatus.PAID) {
            // The money is already with the clinic: the refund is decided by a person, never automatic here.
            appointmentNotification.notifyManualRefundNeeded(updated, updated.getPaymentId(),
                    "a consulta foi cancelada após o pagamento");
        }
        businessMetrics.recordAppointmentCanceled();
        return mapper.toResponseDTO(updated);
    }

    // As with exams: a canceled booking must not leave the request stuck as SCHEDULED.
    private void releaseProcedureRequest(String appointmentId) {
        procedureRequestRepository.findByAppointmentId(appointmentId)
                .filter(request -> request.getStatus() == ProcedureRequestStatus.SCHEDULED)
                .ifPresent(request -> {
                    request.setAppointment(null);
                    request.setStatus(ProcedureRequestStatus.PENDING);
                    procedureRequestRepository.save(request);
                });
    }
}
