package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetAllAppointmentsServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    AppointmentMapper mapper;

    GetAllAppointmentsService service;

    @BeforeEach
    void setUp() {
        service = new GetAllAppointmentsService(appointmentRepository, mapper);
    }

    @Test
    void execute_returnsPageOfAppointmentDTOs() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Appointment appointment = createMockAppointment("appt-1");
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appointment), pageable, 1);

        AppointmentResponseDTO dto = AppointmentResponseDTO.builder()
                .id("appt-1")
                .patientName("João")
                .professionalName("Dra. Ana")
                .status(AppointmentStatus.CONFIRMED)
                .build();

        when(appointmentRepository.findAll(pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        Page<AppointmentResponseDTO> result = service.execute(pageable);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0)).isEqualTo(dto);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(appointmentRepository).findAll(pageable);
        verify(mapper).toResponseDTO(appointment);
    }

    @Test
    void execute_emptyPage_returnsEmptyPage() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Appointment> emptyPage = new PageImpl<>(List.of(), pageable, 0);

        when(appointmentRepository.findAll(pageable)).thenReturn(emptyPage);

        // When
        Page<AppointmentResponseDTO> result = service.execute(pageable);

        // Then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        verify(appointmentRepository).findAll(pageable);
    }

    @Test
    void execute_multipleAppointments_mapsAll() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Appointment appt1 = createMockAppointment("appt-1");
        Appointment appt2 = createMockAppointment("appt-2");
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appt1, appt2), pageable, 2);

        AppointmentResponseDTO dto1 = AppointmentResponseDTO.builder().id("appt-1").build();
        AppointmentResponseDTO dto2 = AppointmentResponseDTO.builder().id("appt-2").build();

        when(appointmentRepository.findAll(pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appt1)).thenReturn(dto1);
        when(mapper.toResponseDTO(appt2)).thenReturn(dto2);

        // When
        Page<AppointmentResponseDTO> result = service.execute(pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent()).containsExactly(dto1, dto2);
        verify(mapper).toResponseDTO(appt1);
        verify(mapper).toResponseDTO(appt2);
    }

    @Test
    void execute_respectsPagination() {
        // Given
        Pageable pageable = PageRequest.of(1, 5);
        Appointment appointment = createMockAppointment("appt-1");
        Page<Appointment> appointmentPage = new PageImpl<>(List.of(appointment), pageable, 15);

        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id("appt-1").build();

        when(appointmentRepository.findAll(pageable)).thenReturn(appointmentPage);
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        Page<AppointmentResponseDTO> result = service.execute(pageable);

        // Then
        assertThat(result.getNumber()).isEqualTo(1);
        assertThat(result.getSize()).isEqualTo(5);
        assertThat(result.getTotalElements()).isEqualTo(15);
        verify(appointmentRepository).findAll(pageable);
    }

    private Appointment createMockAppointment(String id) {
        User patientUser = User.builder()
                .id("u-1")
                .email("p@email.com")
                .name("João")
                .password("x")
                .role(UserRole.PATIENT)
                .build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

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
