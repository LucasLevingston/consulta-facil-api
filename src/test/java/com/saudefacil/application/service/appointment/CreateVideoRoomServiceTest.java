package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.VideoRoomResponseDTO;
import com.saudefacil.core.exception.VideoRoomUnavailableException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.VideoCallPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CreateVideoRoomServiceTest {

    @Mock VideoCallPort videoCallPort;
    @Mock AppointmentRepositoryPort appointmentRepository;

    CreateVideoRoomService service;
    private final Clock clock = Clock.system(ZoneId.of("America/Fortaleza"));

    private Appointment appointment;
    private User patientUser;
    private User professionalUser;

    @BeforeEach
    void setUp() {
        service = new CreateVideoRoomService(videoCallPort, appointmentRepository, clock);
        patientUser = User.builder()
                .id("patient-1")
                .email("patient@example.com")
                .name("João")
                .password("x")
                .role(UserRole.PATIENT)
                .build();

        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        professionalUser = User.builder()
                .id("professional-1")
                .email("prof@example.com")
                .name("Dr. Silva")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();

        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("pr-1");
        professional.setUser(professionalUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setScheduledAt(LocalDateTime.of(2025, 1, 15, 14, 0));
    }

    @Test
    void execute_asPatient_returnsVideoRoomWithToken() {
        VideoCallPort.VideoCallResult roomResult = new VideoCallPort.VideoCallResult(
                "https://daily.co/my-room",
                "",
                "2025-01-15T15:30:00Z"
        );
        VideoCallPort.VideoCallResult tokenResult = new VideoCallPort.VideoCallResult(
                "",
                "token-abc123",
                "2025-01-15T15:30:00Z"
        );

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(videoCallPort.createRoom(eq("appt-1"), anyLong())).thenReturn(roomResult);
        when(videoCallPort.createToken(eq("my-room"), eq("patient-1"), anyLong())).thenReturn(tokenResult);

        VideoRoomResponseDTO result = service.execute("appt-1", "patient-1");

        assertThat(result)
                .isNotNull()
                .extracting("roomUrl", "token")
                .containsExactly("https://daily.co/my-room", "token-abc123");

        verify(videoCallPort).createRoom(eq("appt-1"), anyLong());
        verify(videoCallPort).createToken(eq("my-room"), eq("patient-1"), anyLong());
    }

    @Test
    void execute_asProfessional_returnsVideoRoomWithToken() {
        VideoCallPort.VideoCallResult roomResult = new VideoCallPort.VideoCallResult(
                "https://daily.co/my-room",
                "",
                "2025-01-15T15:30:00Z"
        );
        VideoCallPort.VideoCallResult tokenResult = new VideoCallPort.VideoCallResult(
                "",
                "token-prof456",
                "2025-01-15T15:30:00Z"
        );

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(videoCallPort.createRoom(eq("appt-1"), anyLong())).thenReturn(roomResult);
        when(videoCallPort.createToken(eq("my-room"), eq("professional-1"), anyLong())).thenReturn(tokenResult);

        VideoRoomResponseDTO result = service.execute("appt-1", "professional-1");

        assertThat(result)
                .isNotNull()
                .extracting("roomUrl", "token")
                .containsExactly("https://daily.co/my-room", "token-prof456");

        verify(videoCallPort).createRoom(eq("appt-1"), anyLong());
        verify(videoCallPort).createToken(eq("my-room"), eq("professional-1"), anyLong());
    }

    @Test
    void execute_appointmentNotFound_throwsEntityNotFoundException() {
        when(appointmentRepository.findById("bad-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("bad-id", "patient-1"))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Appointment not found");
    }

    @Test
    void execute_userNotParticipant_throwsAccessDeniedException() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute("appt-1", "unauthorized-user-1"))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("Only appointment participants can access video room");
    }

    @Test
    void execute_roomCreationFails_throwsVideoRoomUnavailable() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(videoCallPort.createRoom(eq("appt-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("", "", ""));

        assertThatThrownBy(() -> service.execute("appt-1", "patient-1"))
                .isInstanceOf(VideoRoomUnavailableException.class);

        verify(videoCallPort, never()).createToken(anyString(), anyString(), anyLong());
    }

    @Test
    void execute_tokenCreationFails_throwsVideoRoomUnavailable() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(videoCallPort.createRoom(eq("appt-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("https://daily.co/my-room", "", "2025-01-15T15:30:00Z"));
        when(videoCallPort.createToken(eq("my-room"), eq("patient-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("", "", ""));

        assertThatThrownBy(() -> service.execute("appt-1", "patient-1"))
                .isInstanceOf(VideoRoomUnavailableException.class);
    }

    @Test
    void execute_extractsRoomNameFromUrl() {
        VideoCallPort.VideoCallResult roomResult = new VideoCallPort.VideoCallResult(
                "https://daily.co/example-room-name",
                "",
                "2025-01-15T15:30:00Z"
        );
        VideoCallPort.VideoCallResult tokenResult = new VideoCallPort.VideoCallResult(
                "",
                "token-xyz",
                "2025-01-15T15:30:00Z"
        );

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(videoCallPort.createRoom(eq("appt-1"), anyLong())).thenReturn(roomResult);
        when(videoCallPort.createToken(eq("example-room-name"), eq("patient-1"), anyLong())).thenReturn(tokenResult);

        VideoRoomResponseDTO result = service.execute("appt-1", "patient-1");

        assertThat(result).isNotNull();
        verify(videoCallPort).createToken(eq("example-room-name"), eq("patient-1"), anyLong());
    }

    @Test
    void execute_expiresNinetyMinutesAfterTheBusinessWallClockTime() {
        long expected = appointment.getScheduledAt().plusMinutes(90).atZone(clock.getZone()).toEpochSecond();
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(videoCallPort.createRoom("appt-1", expected))
                .thenReturn(new VideoCallPort.VideoCallResult("https://daily.co/my-room", "", ""));
        when(videoCallPort.createToken(anyString(), anyString(), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("", "token-abc", ""));

        service.execute("appt-1", "patient-1");

        verify(videoCallPort).createRoom("appt-1", expected);
    }
}
