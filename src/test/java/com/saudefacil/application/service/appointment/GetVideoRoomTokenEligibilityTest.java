package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.VideoRoomResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentPaymentStatus;
import com.saudefacil.domain.enums.AppointmentStatus;
import java.math.BigDecimal;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetVideoRoomTokenEligibilityTest {

    @Mock
    private VideoCallPort videoCallPort;

    @Mock
    private AppointmentRepositoryPort appointmentRepository;

    private GetVideoRoomTokenService service;
    private final Clock clock = Clock.system(ZoneId.of("America/Fortaleza"));
    private Appointment testAppointment;
    private User patientUser;
    private User professionalUser;
    private PatientProfile patient;
    private ProfessionalProfile professional;

    @BeforeEach
    void setUp() {
        service = new GetVideoRoomTokenService(videoCallPort, appointmentRepository, clock);

        patientUser = User.builder()
                .id("patient-user-1")
                .email("patient@example.com")
                .name("Patient Name")
                .build();

        professionalUser = User.builder()
                .id("professional-user-1")
                .email("prof@example.com")
                .name("Professional Name")
                .build();

        patient = PatientProfile.builder()
                .id("patient-1")
                .user(patientUser)
                .build();

        professional = ProfessionalProfile.builder()
                .id("professional-1")
                .user(professionalUser)
                .build();

        testAppointment = Appointment.builder()
                .id("appointment-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(LocalDateTime.now().plusHours(1))
                .build();

        when(videoCallPort.createRoom(anyString(), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("https://demo.daily.co/appointment-1", "", ""));
    }

    @Test
    void execute_rejectsCanceledAppointment() {
        testAppointment.setStatus(AppointmentStatus.CANCELED);
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(testAppointment));

        assertThatThrownBy(() -> service.execute("appointment-1", "patient-user-1"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(videoCallPort);
    }

    @Test
    void execute_rejectsCompletedAppointment() {
        testAppointment.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(testAppointment));

        assertThatThrownBy(() -> service.execute("appointment-1", "professional-user-1"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(videoCallPort);
    }

    @Test
    void execute_rejectsUnpaidChargeableAppointment() {
        testAppointment.setPaymentAmount(new BigDecimal("150.00"));
        testAppointment.setPaymentStatus(AppointmentPaymentStatus.PENDING_PAYMENT);
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(testAppointment));

        assertThatThrownBy(() -> service.execute("appointment-1", "patient-user-1"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(videoCallPort);
    }

    @Test
    void execute_rejectsRefundedAppointment() {
        testAppointment.setPaymentStatus(AppointmentPaymentStatus.REFUNDED);
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(testAppointment));

        assertThatThrownBy(() -> service.execute("appointment-1", "patient-user-1"))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(videoCallPort);
    }

    @Test
    void execute_returnsToken_whenAppointmentIsSettledOutsideThePlatform() {
        professional.updateConsultationPrice(new BigDecimal("200.00"));
        testAppointment.setPaymentStatus(AppointmentPaymentStatus.UNPAID);
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(testAppointment));
        when(videoCallPort.createToken(eq("appointment-1"), eq("patient-user-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("https://room.example.com", "offline-token", "1"));

        VideoRoomResponseDTO result = service.execute("appointment-1", "patient-user-1");

        assertThat(result.token()).isEqualTo("offline-token");
    }

    @Test
    void execute_returnsToken_whenChargeableAppointmentIsPaid() {
        testAppointment.setPaymentAmount(new BigDecimal("150.00"));
        testAppointment.setPaymentStatus(AppointmentPaymentStatus.PAID);
        when(appointmentRepository.findById("appointment-1")).thenReturn(Optional.of(testAppointment));
        when(videoCallPort.createToken(eq("appointment-1"), eq("patient-user-1"), anyLong()))
                .thenReturn(new VideoCallPort.VideoCallResult("https://room.example.com", "paid-token", "1"));

        VideoRoomResponseDTO result = service.execute("appointment-1", "patient-user-1");

        assertThat(result.token()).isEqualTo("paid-token");
    }
}
