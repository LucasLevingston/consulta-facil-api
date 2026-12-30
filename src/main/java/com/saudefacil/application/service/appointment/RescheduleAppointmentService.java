package com.saudefacil.application.service.appointment;

import com.saudefacil.application.service.subscription.ProfessionalMonthlyAppointmentLimitGuard;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.RescheduleAppointmentUseCase;
import com.saudefacil.application.port.in.command.RescheduleAppointmentCommand;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RescheduleAppointmentService implements RescheduleAppointmentUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final PatientProfileRepositoryPort patientProfileRepository;
    private final OwnershipValidator ownershipValidator;
    private final AppointmentAvailabilityValidator availabilityValidator;
    private final ProfessionalMonthlyAppointmentLimitGuard appointmentLimitGuard;
    private final AppointmentNotificationPort appointmentNotification;

    @Override
    @Transactional
    public AppointmentResponseDTO execute(RescheduleAppointmentCommand command) {
        Appointment appointment = appointmentRepository.findById(command.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", command.appointmentId()));

        ownershipValidator.verifyAppointmentAccess(appointment, command.authenticatedUserId());

        // Lock order as in AppointmentBookingService: the patient row first, then the professional's agenda.
        patientProfileRepository.findByUserIdForUpdate(appointment.getPatient().getUser().getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Patient profile not found for user: " + appointment.getPatient().getUser().getId()));

        Integer duration = appointment.getDurationMinutes();
        if (duration == null && appointment.getService() != null) {
            duration = appointment.getService().getDurationMinutes();
        }
        int resolvedDuration = availabilityValidator.validate(new BookingSlot(
                appointment.getProfessional().getId(), command.newScheduledAt(), duration, appointment.getId()));
        availabilityValidator.assertPatientFree(appointment.getPatient().getId(), command.newScheduledAt(),
                resolvedDuration, appointment.getId());
        appointmentLimitGuard.ensureCanReschedule(appointment.getProfessional(), appointment, command.newScheduledAt());
        appointment.setDurationMinutes(resolvedDuration);

        appointment.reschedule(command.newScheduledAt(), command.newReason());

        Appointment saved = appointmentRepository.save(appointment);
        appointmentNotification.notifyRescheduled(saved);
        return toResponseDTO(saved);
    }

    // --- backward-compat bridge used by tests that still build the old DTO ---
    @Transactional
    public AppointmentResponseDTO execute(String appointmentId, String authenticatedUserId,
                                          com.saudefacil.api.dto.appointment.RescheduleAppointmentDTO dto) {
        return execute(new RescheduleAppointmentCommand(
                appointmentId, authenticatedUserId, dto.getScheduledAt(), dto.getReason()));
    }

    private AppointmentResponseDTO toResponseDTO(Appointment appointment) {
        return AppointmentResponseDTO.builder()
                .id(appointment.getId())
                .patientName(appointment.getPatient().getUser().getName())
                .patientId(appointment.getPatient().getId())
                .professionalName(appointment.getProfessional().getUser().getName())
                .professionalId(appointment.getProfessional().getId())
                .specialty(appointment.getProfessional().getSpecialty() != null ? appointment.getProfessional().getSpecialty().name() : null)
                .scheduledAt(appointment.getScheduledAt())
                .previousScheduledAt(appointment.getPreviousScheduledAt())
                .checkedInAt(appointment.getCheckedInAt())
                .calledAt(appointment.getCalledAt())
                .reason(appointment.getReason())
                .notes(appointment.getNotes())
                .modality(appointment.getModality())
                .meetLink(appointment.getMeetLink())
                .status(appointment.getStatus())
                .cancellationReason(appointment.getCancellationReason())
                .paymentStatus(appointment.getPaymentStatus())
                .paymentAmount(appointment.getPaymentAmount())
                .rating(appointment.getRating())
                .ratingComment(appointment.getRatingComment())
                .createdAt(appointment.getCreatedAt())
                .updatedAt(appointment.getUpdatedAt())
                .build();
    }
}
