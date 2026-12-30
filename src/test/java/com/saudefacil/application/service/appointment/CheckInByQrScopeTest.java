package com.saudefacil.application.service.appointment;

import java.time.Clock;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicReceptionist;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicReceptionistRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CheckInByQrService staff scope Tests")
class CheckInByQrScopeTest {

    private static final String SECRET = "test-secret-key-that-is-long-enough-for-hs512-algorithm-at-least-64-characters";

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ClinicReceptionistRepositoryPort receptionistRepository;
    @Mock ProfessionalProfileRepositoryPort professionalRepository;

    CheckInByQrService service;
    Appointment appointment;

    @BeforeEach
    void setUp() {
        ListAwaitingCheckInService list = new ListAwaitingCheckInService(appointmentRepository,
                receptionistRepository, professionalRepository, Clock.systemDefaultZone());
        service = new CheckInByQrService(appointmentRepository, list, Clock.systemDefaultZone());
        ReflectionTestUtils.setField(service, "jwtSecret", SECRET);

        User patientUser = User.builder().id("u-patient-1").name("Paciente Fictício").build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder().id("u-prof-1").name("Profissional Fictício").build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setScheduledAt(LocalDateTime.now());
        appointment.setStatus(AppointmentStatus.CONFIRMED);
    }

    private String token(String appointmentId) {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(appointmentId)
                .claims(Map.of("type", "CHECKIN"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(key)
                .compact();
    }

    private void receptionistOfClinic(String clinicId) {
        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        when(receptionistRepository.findByUserId("rec-1"))
                .thenReturn(List.of(ClinicReceptionist.builder().id("r-1").clinic(clinic).build()));
    }

    private void clinicQueueHolds(String clinicId, List<Appointment> appointments) {
        when(appointmentRepository.findClinicQueueAppointments(eq(clinicId), anyList(), any(), any()))
                .thenReturn(appointments);
    }

    @Test
    @DisplayName("receptionist can check in an appointment of their clinic's queue")
    void receptionistOfSameClinic_checksIn() {
        receptionistOfClinic("c-1");
        clinicQueueHolds("c-1", List.of(appointment));
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = service.execute(token("appt-1"), "rec-1", "ROLE_RECEPTIONIST");

        assertThat(result.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
        verify(appointmentRepository).save(appointment);
    }

    @Test
    @DisplayName("receptionist cannot check in an appointment of another clinic")
    void receptionistOfOtherClinic_isRefused() {
        receptionistOfClinic("c-2");
        clinicQueueHolds("c-2", List.of());
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(token("appt-1"), "rec-1", "ROLE_RECEPTIONIST"))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("professional can check in an appointment of their own agenda")
    void professionalOwnAgenda_checksIn() {
        when(professionalRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(
                ProfessionalProfile.builder().id("prof-1").build()));
        when(appointmentRepository.findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                eq("prof-1"), anyList(), any(), any())).thenReturn(List.of(appointment));
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        var result = service.execute(token("appt-1"), "u-prof-1", "ROLE_PROFESSIONAL");

        assertThat(result.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    @DisplayName("professional cannot check in an appointment of another professional")
    void professionalOtherAgenda_isRefused() {
        when(professionalRepository.findByUserId("u-prof-1")).thenReturn(Optional.of(
                ProfessionalProfile.builder().id("prof-2").build()));
        when(appointmentRepository.findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                eq("prof-2"), anyList(), any(), any())).thenReturn(List.of());
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(token("appt-1"), "u-prof-1", "ROLE_PROFESSIONAL"))
                .isInstanceOf(AccessDeniedException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("an unknown staff role is refused")
    void unknownRole_isRefused() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(token("appt-1"), "x-1", "ROLE_UNKNOWN"))
                .isInstanceOf(AccessDeniedException.class);
        verify(appointmentRepository, never()).save(any());
    }
}
