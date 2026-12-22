package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.QrCheckInTokenDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("GenerateCheckInTokenService Tests")
class GenerateCheckInTokenServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    GenerateCheckInTokenService service;
    Appointment appointment;
    String testJwtSecret = "test-secret-key-that-is-long-enough-for-hs512-algorithm-at-least-64-characters";

    @BeforeEach
    void setUp() {
        service = new GenerateCheckInTokenService(appointmentRepository);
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
        appointment.setStatus(AppointmentStatus.CONFIRMED);
    }

    @Test
    @DisplayName("Should generate valid check-in token for CONFIRMED appointment")
    void generateTokenConfirmedAppointment_successfullyGeneratesToken() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        QrCheckInTokenDTO result = service.execute("appt-1", "u-patient-1");

        assertThat(result).isNotNull();
        assertThat(result.getAppointmentId()).isEqualTo("appt-1");
        assertThat(result.getToken()).isNotBlank();
    }

    @Test
    @DisplayName("Should generate valid check-in token for PENDING appointment")
    void generateTokenPendingAppointment_successfullyGeneratesToken() {
        appointment.setStatus(AppointmentStatus.PENDING);
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        QrCheckInTokenDTO result = service.execute("appt-1", "u-patient-1");

        assertThat(result).isNotNull();
        assertThat(result.getToken()).isNotBlank();
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when appointment not found")
    void generateTokenAppointmentNotFound_throwsResourceNotFound() {
        when(appointmentRepository.findById("non-existent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("non-existent", "u-patient-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment")
                .hasMessageContaining("non-existent");
    }

    @Test
    @DisplayName("Should throw BadRequestException when patient does not own appointment")
    void generateTokenWrongPatient_throwsBadRequestException() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute("appt-1", "u-different-patient"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Appointment does not belong to this patient");
    }

    @Test
    @DisplayName("Should throw BadRequestException when appointment status is COMPLETED")
    void generateTokenCompletedAppointment_throwsBadRequestException() {
        appointment.setStatus(AppointmentStatus.COMPLETED);
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute("appt-1", "u-patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not in a check-in eligible status");
    }

    @Test
    @DisplayName("Should throw BadRequestException when appointment status is CANCELED")
    void generateTokenCanceledAppointment_throwsBadRequestException() {
        appointment.setStatus(AppointmentStatus.CANCELED);
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute("appt-1", "u-patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not in a check-in eligible status");
    }

    @Test
    @DisplayName("Should throw BadRequestException when appointment status is CHECKED_IN")
    void generateTokenCheckedInAppointment_throwsBadRequestException() {
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute("appt-1", "u-patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not in a check-in eligible status");
    }

    @Test
    @DisplayName("Should throw BadRequestException when appointment status is IN_PROGRESS")
    void generateTokenInProgressAppointment_throwsBadRequestException() {
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute("appt-1", "u-patient-1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not in a check-in eligible status");
    }

    @Test
    @DisplayName("Should generate valid JWT token with correct subject and claims")
    void generateTokenValidAppointment_tokenHasCorrectClaims() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        QrCheckInTokenDTO result = service.execute("appt-1", "u-patient-1");

        SecretKey key = Keys.hmacShaKeyFor(testJwtSecret.getBytes(StandardCharsets.UTF_8));
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(result.getToken()).getPayload();

        assertThat(claims.getSubject()).isEqualTo("appt-1");
        assertThat(claims.get("type", String.class)).isEqualTo("CHECKIN");
        assertThat(claims.getIssuedAt()).isNotNull();
        assertThat(claims.getExpiration()).isNotNull();
    }

    @Test
    @DisplayName("Should generate token with 1-hour expiration")
    void generateTokenValidAppointment_tokenExpiresIn1Hour() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        long beforeExecution = System.currentTimeMillis();
        QrCheckInTokenDTO result = service.execute("appt-1", "u-patient-1");
        long afterExecution = System.currentTimeMillis();

        SecretKey key = Keys.hmacShaKeyFor(testJwtSecret.getBytes(StandardCharsets.UTF_8));
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(result.getToken()).getPayload();

        long expirationTime = claims.getExpiration().getTime();
        long expectedExpirationTime = afterExecution + 3_600_000;

        assertThat(expirationTime).isGreaterThanOrEqualTo(expectedExpirationTime - 100)
                .isLessThanOrEqualTo(expectedExpirationTime + 100);
    }

    @Test
    @DisplayName("Should generate unique tokens for the same appointment on separate calls")
    void generateTokenMultipleCalls_generatesUniqueTokens() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        QrCheckInTokenDTO result1 = service.execute("appt-1", "u-patient-1");
        QrCheckInTokenDTO result2 = service.execute("appt-1", "u-patient-1");

        assertThat(result1.getToken()).isNotEqualTo(result2.getToken());
        assertThat(result1.getAppointmentId()).isEqualTo(result2.getAppointmentId());
    }
}
