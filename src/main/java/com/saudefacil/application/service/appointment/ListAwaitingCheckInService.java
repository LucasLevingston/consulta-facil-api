package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.ListAwaitingCheckInUseCase;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Front desk check-in: a receptionist only sees and queues today's appointments of the
 * clinics they work for, a professional only their own, an admin all of them.
 */
@Service
@RequiredArgsConstructor
public class ListAwaitingCheckInService implements ListAwaitingCheckInUseCase {

    private static final List<AppointmentStatus> AWAITING =
            List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);

    /** Every status: the staff scope of today's appointments does not depend on their status. */
    private static final List<AppointmentStatus> ANY_STATUS = List.of(AppointmentStatus.values());

    private final AppointmentRepositoryPort appointmentRepository;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> execute(String userId, String role) {
        return queue(userId, role, AWAITING).stream()
                .sorted(Comparator.comparing(Appointment::getScheduledAt))
                .map(this::toDTO)
                .toList();
    }

    /**
     * Whether the staff member may act on this appointment today, whatever its status
     * (already checked in, canceled...). Only the clinic and professional restriction applies here.
     */
    boolean inStaffScope(String appointmentId, String userId, String role) {
        return queue(userId, role, ANY_STATUS).stream().anyMatch(a -> a.getId().equals(appointmentId));
    }

    private List<Appointment> queue(String userId, String role, List<AppointmentStatus> statuses) {
        LocalDateTime start = LocalDate.now(clock).atStartOfDay();
        LocalDateTime end = start.plusDays(1).minusNanos(1000);

        return switch (role) {
            case "ROLE_ADMIN" -> appointmentRepository
                    .findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(statuses, start, end);
            case "ROLE_PROFESSIONAL" -> appointmentRepository
                    .findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                            professionalProfileRepository.findByUserId(userId)
                                    .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", userId))
                                    .getId(),
                            statuses, start, end);
            case "ROLE_RECEPTIONIST" -> clinicReceptionistRepository.findByUserId(userId).stream()
                    .flatMap(r -> appointmentRepository
                            .findClinicQueueAppointments(r.getClinic().getId(), statuses, start, end)
                            .stream())
                    .distinct()
                    .toList();
            default -> List.of();
        };
    }

    private AppointmentResponseDTO toDTO(Appointment a) {
        return AppointmentResponseDTO.builder()
                .id(a.getId())
                .patientName(a.getPatient().getUser().getName())
                .patientId(a.getPatient().getId())
                .professionalName(a.getProfessional().getUser().getName())
                .professionalId(a.getProfessional().getId())
                .specialty(a.getProfessional().getSpecialty() != null ? a.getProfessional().getSpecialty().name() : null)
                .scheduledAt(a.getScheduledAt())
                .checkedInAt(a.getCheckedInAt())
                .reason(a.getReason())
                .status(a.getStatus())
                .modality(a.getModality())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
