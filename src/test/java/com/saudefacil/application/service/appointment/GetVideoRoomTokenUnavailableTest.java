package com.saudefacil.application.service.appointment;

import com.saudefacil.core.exception.VideoRoomUnavailableException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.VideoCallPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetVideoRoomTokenUnavailableTest {

    @Mock VideoCallPort videoCallPort;
    @Mock AppointmentRepositoryPort appointmentRepository;

    GetVideoRoomTokenService service;
    private final Clock clock = Clock.system(ZoneId.of("America/Fortaleza"));
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        service = new GetVideoRoomTokenService(videoCallPort, appointmentRepository, clock);
        User patientUser = User.builder().id("patient-user-1").email("p@example.com").name("P").build();
        User professionalUser = User.builder().id("professional-user-1").email("d@example.com").name("D").build();
        appointment = Appointment.builder()
                .id("appointment-1")
                .patient(PatientProfile.builder().id("patient-1").user(patientUser).build())
                .professional(ProfessionalProfile.builder().id("professional-1").user(professionalUser).build())
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .build();
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(appointment));
    }

    @Test
    void execute_roomUnavailable_throwsVideoRoomUnavailable() {
        when(videoCallPort.createRoom(eq("appointment-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("", "", ""));

        assertThatThrownBy(() -> service.execute("appointment-1", "patient-user-1"))
                .isInstanceOf(VideoRoomUnavailableException.class);

        verify(videoCallPort, never()).createToken(anyString(), anyString(), anyLong());
    }

    @Test
    void execute_tokenUnavailable_throwsVideoRoomUnavailable() {
        when(videoCallPort.createRoom(eq("appointment-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("https://demo.daily.co/appointment-1", "", ""));
        when(videoCallPort.createToken(eq("appointment-1"), eq("patient-user-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("", "", ""));

        assertThatThrownBy(() -> service.execute("appointment-1", "patient-user-1"))
                .isInstanceOf(VideoRoomUnavailableException.class);
    }
}
