package com.saudefacil.application.service.appointment;

import java.time.Clock;
import org.springframework.security.access.AccessDeniedException;
import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.application.port.in.appointment.CheckInByQrUseCase;
import com.saudefacil.application.port.in.appointment.ListAwaitingCheckInUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CheckInByQrService implements CheckInByQrUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final ListAwaitingCheckInUseCase listAwaitingCheckIn;
    private final Clock clock;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Transactional
    public AppointmentResponseDTO execute(String token, String userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));

        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (Exception e) {
            throw new BadRequestException("Invalid or expired QR code token");
        }

        if (!"CHECKIN".equals(claims.get("type", String.class))) {
            throw new BadRequestException("Token is not a check-in token");
        }

        String appointmentId = claims.getSubject();
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if ("ROLE_PATIENT".equals(role)) {
            if (!appointment.getPatient().getUser().getId().equals(userId)) {
                throw new AccessDeniedException("Appointment does not belong to this patient");
            }
        } else if (listAwaitingCheckIn.execute(userId, role).stream()
                .noneMatch(a -> a.getId().equals(appointmentId))) {
            // Staff scope, same as the front desk: receptionists see their clinics' queue,
            // professionals their own agenda, admins everything.
            throw new AccessDeniedException("Appointment is outside your scope for check-in today");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        // Same rule as the front desk: the queue is for today's appointments only.
        if (!appointment.getScheduledAt().toLocalDate().equals(now.toLocalDate())) {
            throw new BadRequestException("Check-in is only available on the day of the appointment");
        }
        appointment.checkIn(now);
        Appointment saved = appointmentRepository.save(appointment);

        return toResponseDTO(saved);
    }

    private AppointmentResponseDTO toResponseDTO(Appointment a) {
        return AppointmentResponseDTO.builder()
                .id(a.getId())
                .patientName(a.getPatient().getUser().getName())
                .patientId(a.getPatient().getId())
                .professionalName(a.getProfessional().getUser().getName())
                .professionalId(a.getProfessional().getId())
                .specialty(a.getProfessional().getSpecialty() != null ? a.getProfessional().getSpecialty().name() : null)
                .scheduledAt(a.getScheduledAt())
                .previousScheduledAt(a.getPreviousScheduledAt())
                .checkedInAt(a.getCheckedInAt())
                .calledAt(a.getCalledAt())
                .reason(a.getReason())
                .notes(a.getNotes())
                .modality(a.getModality())
                .meetLink(a.getMeetLink())
                .status(a.getStatus())
                .cancellationReason(a.getCancellationReason())
                .paymentStatus(a.getPaymentStatus())
                .paymentAmount(a.getPaymentAmount())
                .rating(a.getRating())
                .ratingComment(a.getRatingComment())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
