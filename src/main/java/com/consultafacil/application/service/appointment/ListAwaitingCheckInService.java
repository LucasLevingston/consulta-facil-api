package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.application.port.in.appointment.ListAwaitingCheckInUseCase;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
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

    private final AppointmentRepositoryPort appointmentRepository;
    private final ClinicReceptionistRepositoryPort clinicReceptionistRepository;
    private final ProfessionalProfileRepositoryPort professionalProfileRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> execute(String userId, String role) {
        return awaiting(userId, role).stream().map(this::toDTO).toList();
    }

    private List<Appointment> awaiting(String userId, String role) {
        LocalDateTime start = LocalDate.now(clock).atStartOfDay();
        LocalDateTime end = start.plusDays(1).minusNanos(1000);

        List<Appointment> appointments = switch (role) {
            case "ROLE_ADMIN" -> appointmentRepository
                    .findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(AWAITING, start, end);
            case "ROLE_PROFESSIONAL" -> appointmentRepository
                    .findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                            professionalProfileRepository.findByUserId(userId)
                                    .orElseThrow(() -> new ResourceNotFoundException("ProfessionalProfile", userId))
                                    .getId(),
                            AWAITING, start, end);
            case "ROLE_RECEPTIONIST" -> clinicReceptionistRepository.findByUserId(userId).stream()
                    .flatMap(r -> appointmentRepository
                            .findClinicQueueAppointments(r.getClinic().getId(), AWAITING, start, end)
                            .stream())
                    .distinct()
                    .toList();
            default -> List.of();
        };

        return appointments.stream()
                .sorted(Comparator.comparing(Appointment::getScheduledAt))
                .toList();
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
