package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentModality;
import com.consultafacil.domain.enums.AppointmentPaymentStatus;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetQueueServiceTest {

    @Mock
    private AppointmentRepositoryPort appointmentRepository;

    @Mock
    private ProfessionalProfileRepositoryPort professionalProfileRepository;

    private GetQueueService service;
    private LocalDateTime now;
    private User patientUser;
    private User professionalUser;
    private PatientProfile patient;
    private ProfessionalProfile professional;

    @BeforeEach
    void setUp() {
        service = new GetQueueService(appointmentRepository, professionalProfileRepository);

        now = LocalDateTime.now();

        patientUser = User.builder()
                .id("patient-user-1")
                .email("patient@example.com")
                .name("John Patient")
                .build();

        professionalUser = User.builder()
                .id("professional-user-1")
                .email("prof@example.com")
                .name("Dr. Jane Professional")
                .build();

        patient = PatientProfile.builder()
                .id("patient-1")
                .user(patientUser)
                .build();

        professional = ProfessionalProfile.builder()
                .id("professional-1")
                .user(professionalUser)
                .specialty(Specialty.CARDIOLOGIA)
                .build();
    }

    @Test
    void execute_returnsCheckedInAppointments_forPatient() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .checkedInAt(startOfDay.plusHours(10).plusMinutes(5))
                .status(AppointmentStatus.CHECKED_IN)
                .paymentStatus(AppointmentPaymentStatus.PAID)
                .paymentAmount(new BigDecimal("100.00"))
                .modality(AppointmentModality.IN_PERSON)
                .reason("General checkup")
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo("apt-1");
        assertThat(result.get(0).getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);

        verify(appointmentRepository).findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay);
        verify(professionalProfileRepository, never()).findByUserId(any());
    }

    @Test
    void execute_returnsProfessionalAppointments_onlyForThatProfessional() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        ProfessionalProfile profile = ProfessionalProfile.builder()
                .id("professional-1")
                .user(professionalUser)
                .specialty(Specialty.CARDIOLOGIA)
                .build();

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .checkedInAt(startOfDay.plusHours(10).plusMinutes(5))
                .status(AppointmentStatus.IN_PROGRESS)
                .paymentStatus(AppointmentPaymentStatus.PAID)
                .build();

        when(professionalProfileRepository.findByUserId("professional-user-1"))
                .thenReturn(Optional.of(profile));
        when(appointmentRepository.findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                "professional-1",
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("professional-user-1", "ROLE_PROFESSIONAL");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo("apt-1");

        verify(professionalProfileRepository).findByUserId("professional-user-1");
        verify(appointmentRepository).findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                "professional-1",
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay);
    }

    @Test
    void execute_throwsResourceNotFoundException_whenProfessionalProfileNotFound() {
        when(professionalProfileRepository.findByUserId("unknown-user"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("unknown-user", "ROLE_PROFESSIONAL"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile");

        verify(appointmentRepository, never()).findByProfessionalIdAndStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                any(), any(), any(), any());
    }

    @Test
    void execute_returnsEmptyList_whenNoAppointmentsToday() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(Collections.emptyList());

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).isEmpty();
    }

    @Test
    void execute_mapsAllAppointmentFields() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        LocalDateTime scheduledTime = startOfDay.plusHours(14);
        LocalDateTime checkedInTime = scheduledTime.plusMinutes(10);
        LocalDateTime calledTime = checkedInTime.plusMinutes(15);
        LocalDateTime createdTime = startOfDay.minusDays(1);
        LocalDateTime updatedTime = startOfDay;

        Appointment apt = Appointment.builder()
                .id("apt-123")
                .patient(patient)
                .professional(professional)
                .scheduledAt(scheduledTime)
                .checkedInAt(checkedInTime)
                .calledAt(calledTime)
                .status(AppointmentStatus.CHECKED_IN)
                .paymentStatus(AppointmentPaymentStatus.PAID)
                .paymentAmount(new BigDecimal("250.50"))
                .modality(AppointmentModality.ONLINE)
                .reason("Annual checkup")
                .notes("Patient came early")
                .meetLink("https://meet.example.com/abc123")
                .createdAt(createdTime)
                .updatedAt(updatedTime)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        AppointmentResponseDTO dto = result.get(0);
        assertThat(dto.getId()).isEqualTo("apt-123");
        assertThat(dto.getPatientName()).isEqualTo("John Patient");
        assertThat(dto.getPatientId()).isEqualTo("patient-1");
        assertThat(dto.getProfessionalName()).isEqualTo("Dr. Jane Professional");
        assertThat(dto.getProfessionalId()).isEqualTo("professional-1");
        assertThat(dto.getSpecialty()).isEqualTo("CARDIOLOGIA");
        assertThat(dto.getScheduledAt()).isEqualTo(scheduledTime);
        assertThat(dto.getCheckedInAt()).isEqualTo(checkedInTime);
        assertThat(dto.getCalledAt()).isEqualTo(calledTime);
        assertThat(dto.getReason()).isEqualTo("Annual checkup");
        assertThat(dto.getNotes()).isEqualTo("Patient came early");
        assertThat(dto.getModality()).isEqualTo(AppointmentModality.ONLINE);
        assertThat(dto.getMeetLink()).isEqualTo("https://meet.example.com/abc123");
        assertThat(dto.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
        assertThat(dto.getPaymentStatus()).isEqualTo(AppointmentPaymentStatus.PAID);
        assertThat(dto.getPaymentAmount()).isEqualTo(new BigDecimal("250.50"));
        assertThat(dto.getCreatedAt()).isEqualTo(createdTime);
        assertThat(dto.getUpdatedAt()).isEqualTo(updatedTime);
    }

    @Test
    void execute_includesCheckedInStatus() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    void execute_includesInProgressStatus() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .status(AppointmentStatus.IN_PROGRESS)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AppointmentStatus.IN_PROGRESS);
    }

    @Test
    void execute_excludesCanceledStatus() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        // Service should only query for CHECKED_IN and IN_PROGRESS
        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(Collections.emptyList());

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).isEmpty();
        verify(appointmentRepository).findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay);
    }

    @Test
    void execute_multipleAppointments_orderedByCheckedInAt() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        Appointment apt1 = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(9))
                .checkedInAt(startOfDay.plusHours(9).plusMinutes(5))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        Appointment apt2 = Appointment.builder()
                .id("apt-2")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(10))
                .checkedInAt(startOfDay.plusHours(10).plusMinutes(2))
                .status(AppointmentStatus.IN_PROGRESS)
                .build();

        Appointment apt3 = Appointment.builder()
                .id("apt-3")
                .patient(patient)
                .professional(professional)
                .scheduledAt(startOfDay.plusHours(11))
                .checkedInAt(startOfDay.plusHours(11).plusMinutes(1))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        // Assuming repository returns them already ordered
        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt1, apt2, apt3));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getId()).isEqualTo("apt-1");
        assertThat(result.get(1).getId()).isEqualTo("apt-2");
        assertThat(result.get(2).getId()).isEqualTo("apt-3");
    }

    @Test
    void execute_handlesNullSpecialty() {
        LocalDateTime startOfDay = now.withHour(0).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);

        ProfessionalProfile profNoSpecialty = ProfessionalProfile.builder()
                .id("professional-2")
                .user(professionalUser)
                .specialty(null)
                .build();

        Appointment apt = Appointment.builder()
                .id("apt-1")
                .patient(patient)
                .professional(profNoSpecialty)
                .scheduledAt(startOfDay.plusHours(10))
                .status(AppointmentStatus.CHECKED_IN)
                .build();

        when(appointmentRepository.findByStatusInAndScheduledAtBetweenOrderByCheckedInAt(
                List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS),
                startOfDay, endOfDay))
                .thenReturn(List.of(apt));

        List<AppointmentResponseDTO> result = service.execute("patient-user-1", "ROLE_PATIENT");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSpecialty()).isNull();
    }
}
