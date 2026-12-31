package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.VideoRoomResponseDTO;
import com.saudefacil.application.port.in.appointment.GetVideoRoomTokenUseCase;
import com.saudefacil.core.exception.VideoRoomUnavailableException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.port.out.VideoCallPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetVideoRoomTokenService implements GetVideoRoomTokenUseCase {

    private final VideoCallPort videoCallPort;
    private final AppointmentRepositoryPort appointmentRepository;
    private final Clock clock;

    @Override
    public VideoRoomResponseDTO execute(String appointmentId, String userId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found: " + appointmentId));

        // Verify ownership: patient or professional
        String patientId = appointment.getPatient().getUser().getId();
        String professionalId = appointment.getProfessional().getUser().getId();

        if (!userId.equals(patientId) && !userId.equals(professionalId)) {
            throw new AccessDeniedException("Only appointment participants can access video room");
        }

        VideoRoomEligibility.requireEligible(appointment);

        // Calculate expiry: appointment scheduledAt + 90 minutes
        LocalDateTime expiryDateTime = appointment.getScheduledAt().plusMinutes(90);
        long expiryEpochSeconds = expiryDateTime.atZone(clock.getZone()).toEpochSecond();

        // Same room for both participants: createRoom is idempotent and gives back its URL.
        String roomUrl = videoCallPort.createRoom(appointmentId, expiryEpochSeconds).roomUrl();
        if (roomUrl.isEmpty()) {
            log.warn("[VideoRoom] Room unavailable for appointment {}", appointmentId);
            throw new VideoRoomUnavailableException();
        }
        String roomName = appointmentId;

        // Create token
        VideoCallPort.VideoCallResult tokenResult = videoCallPort.createToken(roomName, userId, expiryEpochSeconds);
        if (tokenResult.token().isEmpty()) {
            log.warn("[VideoRoom] Token unavailable for appointment {}", appointmentId);
            throw new VideoRoomUnavailableException();
        }

        log.info("[VideoRoom] Retrieved video room token for appointment {}", appointmentId);
        return new VideoRoomResponseDTO(roomUrl, tokenResult.token(), tokenResult.expiresAt());
    }
}
