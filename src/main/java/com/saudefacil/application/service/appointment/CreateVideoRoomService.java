package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.VideoRoomResponseDTO;
import com.saudefacil.application.port.in.appointment.CreateVideoRoomUseCase;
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
@Transactional
public class CreateVideoRoomService implements CreateVideoRoomUseCase {

    private final VideoCallPort videoCallPort;
    private final AppointmentRepositoryPort appointmentRepository;
    private final Clock clock;

    @Override
    public VideoRoomResponseDTO execute(String appointmentId, String userId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new EntityNotFoundException("Appointment not found: " + appointmentId));

        // Verify ownership: patient or professional (compare against user IDs, not profile IDs)
        String patientId = appointment.getPatient().getUser().getId();
        String professionalId = appointment.getProfessional().getUser().getId();

        if (!userId.equals(patientId) && !userId.equals(professionalId)) {
            throw new AccessDeniedException("Only appointment participants can access video room");
        }

        VideoRoomEligibility.requireEligible(appointment);

        // Calculate expiry: appointment scheduledAt + 90 minutes
        LocalDateTime expiryDateTime = appointment.getScheduledAt().plusMinutes(90);
        long expiryEpochSeconds = expiryDateTime.atZone(clock.getZone()).toEpochSecond();

        // Create room
        VideoCallPort.VideoCallResult roomResult = videoCallPort.createRoom(appointmentId, expiryEpochSeconds);

        if (roomResult.roomUrl().isEmpty()) {
            log.warn("[VideoRoom] Failed to create room for appointment {}", appointmentId);
            throw new VideoRoomUnavailableException();
        }

        // Extract room name from URL (last segment after last /)
        String roomName = extractRoomName(roomResult.roomUrl());

        // Create token
        VideoCallPort.VideoCallResult tokenResult = videoCallPort.createToken(roomName, userId, expiryEpochSeconds);
        if (tokenResult.token().isEmpty()) {
            log.warn("[VideoRoom] Failed to create token for appointment {}", appointmentId);
            throw new VideoRoomUnavailableException();
        }

        log.info("[VideoRoom] Created video room and token for appointment {}", appointmentId);
        return new VideoRoomResponseDTO(roomResult.roomUrl(), tokenResult.token(), roomResult.expiresAt());
    }

    private String extractRoomName(String roomUrl) {
        int lastSlashIndex = roomUrl.lastIndexOf('/');
        if (lastSlashIndex != -1 && lastSlashIndex < roomUrl.length() - 1) {
            return roomUrl.substring(lastSlashIndex + 1);
        }
        return roomUrl;
    }
}
