package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.patient.PatientProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetPatientAppointmentsServiceTest {

    @Mock
    PatientProfileRepositoryPort patientProfileRepository;

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    AppointmentMapper mapper;

    GetPatientAppointmentsService service;
    PatientProfile patient;

    @BeforeEach
    void setUp() {
        service = new GetPatientAppointmentsService(patientProfileRepository, appointmentRepository, mapper);
        patient = createMockPatient("pp-1", "u-1");
    }

    @Test
    void execute_userViewsOwnAppointments_returnsAppointments() {
        // Given
        String userId = "u-1";
        String authenticatedUserId = "u-1";
        boolean isAdminOrProfessional = false;
        Pageable pageable = PageRequest.of(0, 10);

        Appointment appointment = createMockAppointment("appt-1", patient);
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appointment), pageable, 1);
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder()
                .id("appt-1")
                .patientName("João")
                .status(AppointmentStatus.CONFIRMED)
                .build();

        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByPatientId(patient.getId(), pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        Page<AppointmentResponseDTO> result = service.execute(userId, authenticatedUserId, isAdminOrProfessional, pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0)).isEqualTo(dto);
        verify(patientProfileRepository).findByUserId(userId);
        verify(appointmentRepository).findByPatientId(patient.getId(), pageable);
    }

    @Test
    void execute_adminViewsOtherUserAppointments_returnsAppointments() {
        // Given
        String userId = "u-999";
        String authenticatedAdminId = "u-admin";
        boolean isAdminOrProfessional = true;
        Pageable pageable = PageRequest.of(0, 10);

        Appointment appointment = createMockAppointment("appt-1", patient);
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appointment), pageable, 1);
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id("appt-1").build();

        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByPatientId(patient.getId(), pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        Page<AppointmentResponseDTO> result = service.execute(userId, authenticatedAdminId, isAdminOrProfessional, pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        verify(patientProfileRepository).findByUserId(userId);
        verify(appointmentRepository).findByPatientId(patient.getId(), pageable);
    }

    @Test
    void execute_regularUserViewsOtherUserAppointments_throwsAccessDeniedException() {
        // Given
        String userId = "u-999";
        String authenticatedUserId = "u-1";
        boolean isAdminOrProfessional = false;
        Pageable pageable = PageRequest.of(0, 10);

        // When & Then
        assertThatThrownBy(() -> service.execute(userId, authenticatedUserId, isAdminOrProfessional, pageable))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("only view your own appointments");
    }

    @Test
    void execute_patientNotFound_returnsEmptyPage() {
        // Given
        String userId = "non-existent";
        String authenticatedUserId = "non-existent";
        boolean isAdminOrProfessional = false;
        Pageable pageable = PageRequest.of(0, 10);

        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        // When
        Page<AppointmentResponseDTO> result = service.execute(userId, authenticatedUserId, isAdminOrProfessional, pageable);

        // Then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        verify(patientProfileRepository).findByUserId(userId);
    }

    @Test
    void execute_emptyAppointmentList_returnsEmptyPage() {
        // Given
        String userId = "u-1";
        String authenticatedUserId = "u-1";
        boolean isAdminOrProfessional = false;
        Pageable pageable = PageRequest.of(0, 10);

        Page<Appointment> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByPatientId(patient.getId(), pageable)).thenReturn(emptyPage);

        // When
        Page<AppointmentResponseDTO> result = service.execute(userId, authenticatedUserId, isAdminOrProfessional, pageable);

        // Then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    void execute_multipleAppointments_mapsAll() {
        // Given
        String userId = "u-1";
        String authenticatedUserId = "u-1";
        boolean isAdminOrProfessional = false;
        Pageable pageable = PageRequest.of(0, 10);

        Appointment appt1 = createMockAppointment("appt-1", patient);
        Appointment appt2 = createMockAppointment("appt-2", patient);
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appt1, appt2), pageable, 2);

        AppointmentResponseDTO dto1 = AppointmentResponseDTO.builder().id("appt-1").build();
        AppointmentResponseDTO dto2 = AppointmentResponseDTO.builder().id("appt-2").build();

        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByPatientId(patient.getId(), pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appt1)).thenReturn(dto1);
        when(mapper.toResponseDTO(appt2)).thenReturn(dto2);

        // When
        Page<AppointmentResponseDTO> result = service.execute(userId, authenticatedUserId, isAdminOrProfessional, pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).containsExactly(dto1, dto2);
    }

    @Test
    void execute_respectsPagination() {
        // Given
        String userId = "u-1";
        String authenticatedUserId = "u-1";
        boolean isAdminOrProfessional = false;
        Pageable pageable = PageRequest.of(1, 5);

        Appointment appointment = createMockAppointment("appt-1", patient);
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appointment), pageable, 15);
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id("appt-1").build();

        when(patientProfileRepository.findByUserId(userId)).thenReturn(Optional.of(patient));
        when(appointmentRepository.findByPatientId(patient.getId(), pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        Page<AppointmentResponseDTO> result = service.execute(userId, authenticatedUserId, isAdminOrProfessional, pageable);

        // Then
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(5);
        assertThat(result.getTotalElements()).isEqualTo(15);
    }

    private PatientProfile createMockPatient(String id, String userId) {
        User user = User.builder()
                .id(userId)
                .email("p@email.com")
                .name("João")
                .password("x")
                .role(UserRole.PATIENT)
                .build();
        PatientProfile patient = new PatientProfile();
        patient.setId(id);
        patient.setUser(user);
        return patient;
    }

    private Appointment createMockAppointment(String id, PatientProfile patient) {
        User profUser = User.builder()
                .id("u-2")
                .email("dr@email.com")
                .name("Dra. Ana")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);

        Appointment appointment = new Appointment();
        appointment.setId(id);
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setScheduledAt(LocalDateTime.now().plusDays(5));

        return appointment;
    }
}
