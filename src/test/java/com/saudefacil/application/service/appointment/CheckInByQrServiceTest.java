package com.saudefacil.application.service.appointment;

import java.time.Clock;
import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.PatientProfile;
import com.saudefacil.domain.entity.ProfessionalProfile;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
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
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CheckInByQrService Tests")
class CheckInByQrServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;
    @Mock
    ClinicReceptionistRepositoryPort receptionistRepository;
    @Mock
    ProfessionalProfileRepositoryPort professionalRepository;

    CheckInByQrService service;
    Appointment appointment;
    String testJwtSecret = "test-secret-key-that-is-long-enough-for-hs512-algorithm-at-least-64-characters";

    @BeforeEach
    void setUp() {
        ListAwaitingCheckInService list = new ListAwaitingCheckInService(appointmentRepository,
                receptionistRepository, professionalRepository, Clock.systemDefaultZone());
        service = new CheckInByQrService(appointmentRepository, list, Clock.systemDefaultZone());
        ReflectionTestUtils.setField(service, "jwtSecret", testJwtSecret);

        User patientUser = User.builder()
                .id("u-patient-1")
                .email("patient@email.com")
                .name("João da Silva")
                .password("x")
                .role(UserRole.PATIENT)
                .build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder()
                .id("u-prof-1")
                .email("doctor@email.com")
                .name("Dra. Ana")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);

        appointment = new Appointment();
        appointment.setId("appt-1");
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setScheduledAt(LocalDateTime.now());
        appointment.setStatus(AppointmentStatus.CONFIRMED);

        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private String generateValidCheckInToken(String appointmentId) {
        SecretKey key = Keys.hmacShaKeyFor(testJwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(appointmentId)
                .claims(Map.of("type", "CHECKIN"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(key)
                .compact();
    }

    private String generateInvalidToken() {
        return "invalid.token.here";
    }

    private String generateTokenWithWrongType(String appointmentId) {
        SecretKey key = Keys.hmacShaKeyFor(testJwtSecret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(appointmentId)
                .claims(Map.of("type", "WRONG_TYPE"))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 3_600_000))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Should check in appointment successfully with valid QR token")
    void checkInValidToken_setsStatusCheckedIn() {
        String token = generateValidCheckInToken("appt-1");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        AppointmentResponseDTO result = service.execute(token, "u-patient-1", "ROLE_PATIENT");

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo("appt-1");
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
        assertThat(appointment.getCheckedInAt()).isNotNull();
    }

    @Test
    @DisplayName("Should throw BadRequestException when token is invalid or malformed")
    void checkInInvalidToken_throwsBadRequestException() {
        String invalidToken = generateInvalidToken();

        assertThatThrownBy(() -> service.execute(invalidToken, "u-patient-1", "ROLE_PATIENT"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid or expired QR code token");
    }

    @Test
    @DisplayName("Should throw BadRequestException when token type is not CHECKIN")
    void checkInWrongTokenType_throwsBadRequestException() {
        String wrongTypeToken = generateTokenWithWrongType("appt-1");

        assertThatThrownBy(() -> service.execute(wrongTypeToken, "u-patient-1", "ROLE_PATIENT"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Token is not a check-in token");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when appointment not found")
    void checkInAppointmentNotFound_throwsResourceNotFound() {
        String token = generateValidCheckInToken("non-existent-appt");
        when(appointmentRepository.findById("non-existent-appt")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(token, "u-patient-1", "ROLE_PATIENT"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment")
                .hasMessageContaining("non-existent-appt");
    }

    @Test
    @DisplayName("Should return AppointmentResponseDTO with all appointment details")
    void checkInValidToken_returnsCompleteDTO() {
        String token = generateValidCheckInToken("appt-1");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        AppointmentResponseDTO result = service.execute(token, "u-patient-1", "ROLE_PATIENT");

        assertThat(result.getId()).isEqualTo("appt-1");
        assertThat(result.getPatientName()).isEqualTo("João da Silva");
        assertThat(result.getPatientId()).isEqualTo("pp-1");
        assertThat(result.getProfessionalName()).isEqualTo("Dra. Ana");
        assertThat(result.getProfessionalId()).isEqualTo("prof-1");
        assertThat(result.getSpecialty()).isEqualTo("CARDIOLOGIA");
        assertThat(result.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    @DisplayName("Should handle expired token as invalid")
    void checkInExpiredToken_throwsBadRequestException() {
        SecretKey key = Keys.hmacShaKeyFor(testJwtSecret.getBytes(StandardCharsets.UTF_8));
        String expiredToken = Jwts.builder()
                .subject("appt-1")
                .claims(Map.of("type", "CHECKIN"))
                .issuedAt(new Date(System.currentTimeMillis() - 10_000))
                .expiration(new Date(System.currentTimeMillis() - 1_000))
                .signWith(key)
                .compact();

        assertThatThrownBy(() -> service.execute(expiredToken, "u-patient-1", "ROLE_PATIENT"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid or expired QR code token");
    }

    @Test
    @DisplayName("Should save appointment after checking in")
    void checkInValidToken_savesAppointment() {
        String token = generateValidCheckInToken("appt-1");
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        service.execute(token, "u-patient-1", "ROLE_PATIENT");

        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    @DisplayName("should not let a patient check in someone else's appointment")
    void rejectsOtherPatient() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(generateValidCheckInToken("appt-1"), "u-other", "ROLE_PATIENT"))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should reject QR check-in outside the appointment day")
    void checkInOnAnotherDay_isRejected() {
        appointment.setScheduledAt(LocalDateTime.now().plusDays(3));
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(generateValidCheckInToken("appt-1"), "u-patient-1", "ROLE_PATIENT"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("day of the appointment");
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
        verify(appointmentRepository, never()).save(any());
    }
}
