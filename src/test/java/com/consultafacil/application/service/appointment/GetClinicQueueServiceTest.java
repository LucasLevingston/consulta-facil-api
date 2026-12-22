package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.PatientProfile;
import com.consultafacil.domain.entity.ProfessionalProfile;
import com.consultafacil.domain.entity.User;
import com.consultafacil.domain.enums.AppointmentModality;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("GetClinicQueueService Tests")
class GetClinicQueueServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    GetClinicQueueService service;
    PatientProfile patient;
    ProfessionalProfile professional;

    @BeforeEach
    void setUp() {
        service = new GetClinicQueueService(appointmentRepository);

        User patientUser = User.builder()
                .id("u-patient-1")
                .email("patient@email.com")
                .name("João da Silva")
                .password("x")
                .role(UserRole.PATIENT)
                .build();
        patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder()
                .id("u-prof-1")
                .email("doctor@email.com")
                .name("Dra. Ana")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();
        professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);
    }

    private Appointment createAppointment(String id, AppointmentStatus status) {
        Appointment appointment = new Appointment();
        appointment.setId(id);
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setStatus(status);
        appointment.setScheduledAt(LocalDateTime.now());
        return appointment;
    }

    @Test
    @DisplayName("Should return empty list when no appointments in queue")
    void getQueueEmptyQueue_returnsEmptyList() {
        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of());

        List<AppointmentResponseDTO> result = service.execute("clinic-1");

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Should return only CHECKED_IN and IN_PROGRESS appointments")
    void getQueueMixedStatuses_returnsOnlyQueuedAppointments() {
        Appointment checkedIn = createAppointment("appt-1", AppointmentStatus.CHECKED_IN);
        Appointment inProgress = createAppointment("appt-2", AppointmentStatus.IN_PROGRESS);

        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of(checkedIn, inProgress));

        List<AppointmentResponseDTO> result = service.execute("clinic-1");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo("appt-1");
        assertThat(result.get(1).getId()).isEqualTo("appt-2");
    }

    @Test
    @DisplayName("Should query appointments for today only")
    void getQueueValidClinic_queriesForCurrentDay() {
        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of());

        service.execute("clinic-1");

        ArgumentCaptor<LocalDateTime> startCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> endCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

        verify(appointmentRepository).findClinicQueueAppointments(
                eq("clinic-1"), any(), startCaptor.capture(), endCaptor.capture());

        LocalDateTime start = startCaptor.getValue();
        LocalDateTime end = endCaptor.getValue();

        assertThat(start.toLocalDate()).isEqualTo(LocalDate.now());
        assertThat(start.getHour()).isEqualTo(0);
        assertThat(start.getMinute()).isEqualTo(0);
        assertThat(start.getSecond()).isEqualTo(0);

        assertThat(end.toLocalDate()).isEqualTo(LocalDate.now().plusDays(1));
        assertThat(end.getHour()).isEqualTo(0);
    }

    @Test
    @DisplayName("Should map appointments to DTOs with patient and professional details")
    void getQueueValidAppointments_mapsAllDetails() {
        Appointment appointment = createAppointment("appt-1", AppointmentStatus.CHECKED_IN);
        appointment.setReason("Consulta de rotina");
        appointment.setNotes("Paciente com histórico de hipertensão");

        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of(appointment));

        List<AppointmentResponseDTO> result = service.execute("clinic-1");

        assertThat(result).hasSize(1);
        AppointmentResponseDTO dto = result.get(0);
        assertThat(dto.getId()).isEqualTo("appt-1");
        assertThat(dto.getPatientName()).isEqualTo("João da Silva");
        assertThat(dto.getPatientId()).isEqualTo("pp-1");
        assertThat(dto.getProfessionalName()).isEqualTo("Dra. Ana");
        assertThat(dto.getProfessionalId()).isEqualTo("prof-1");
        assertThat(dto.getSpecialty()).isEqualTo("CARDIOLOGIA");
        assertThat(dto.getReason()).isEqualTo("Consulta de rotina");
        assertThat(dto.getNotes()).isEqualTo("Paciente com histórico de hipertensão");
        assertThat(dto.getStatus()).isEqualTo(AppointmentStatus.CHECKED_IN);
    }

    @Test
    @DisplayName("Should return multiple appointments in order")
    void getQueueMultipleAppointments_returnsInOrder() {
        Appointment appt1 = createAppointment("appt-1", AppointmentStatus.CHECKED_IN);
        Appointment appt2 = createAppointment("appt-2", AppointmentStatus.IN_PROGRESS);
        Appointment appt3 = createAppointment("appt-3", AppointmentStatus.CHECKED_IN);

        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of(appt1, appt2, appt3));

        List<AppointmentResponseDTO> result = service.execute("clinic-1");

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getId()).isEqualTo("appt-1");
        assertThat(result.get(1).getId()).isEqualTo("appt-2");
        assertThat(result.get(2).getId()).isEqualTo("appt-3");
    }

    @Test
    @DisplayName("Should include modality in DTO")
    void getQueueValidAppointments_includesModality() {
        Appointment appointment = createAppointment("appt-1", AppointmentStatus.CHECKED_IN);
        appointment.setModality(AppointmentModality.IN_PERSON);

        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of(appointment));

        List<AppointmentResponseDTO> result = service.execute("clinic-1");

        assertThat(result.get(0).getModality()).isEqualTo(AppointmentModality.IN_PERSON);
    }

    @Test
    @DisplayName("Should include timing details in DTO")
    void getQueueValidAppointments_includesTimingDetails() {
        LocalDateTime scheduledTime = LocalDateTime.now();
        Appointment appointment = createAppointment("appt-1", AppointmentStatus.CHECKED_IN);
        appointment.setScheduledAt(scheduledTime);

        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-1"), any(), any(), any())).thenReturn(List.of(appointment));

        List<AppointmentResponseDTO> result = service.execute("clinic-1");

        assertThat(result.get(0).getScheduledAt()).isEqualTo(scheduledTime);
    }

    @Test
    @DisplayName("Should handle clinic ID parameter correctly")
    void getQueueDifferentClinics_queriesCorrectClinic() {
        when(appointmentRepository.findClinicQueueAppointments(
                eq("clinic-123"), any(), any(), any())).thenReturn(List.of());

        service.execute("clinic-123");

        verify(appointmentRepository).findClinicQueueAppointments(
                eq("clinic-123"), any(), any(), any());
    }

    @Test
    @DisplayName("Should use statuses filter with CHECKED_IN and IN_PROGRESS")
    void getQueueValidClinic_usesCorrectStatusFilter() {
        when(appointmentRepository.findClinicQueueAppointments(
                any(), any(), any(), any())).thenReturn(List.of());

        service.execute("clinic-1");

        ArgumentCaptor<List> statusCaptor = ArgumentCaptor.forClass(List.class);

        verify(appointmentRepository).findClinicQueueAppointments(
                any(), statusCaptor.capture(), any(), any());

        List<AppointmentStatus> statuses = statusCaptor.getValue();
        assertThat(statuses).containsExactly(
                AppointmentStatus.CHECKED_IN,
                AppointmentStatus.IN_PROGRESS
        );
    }
}
