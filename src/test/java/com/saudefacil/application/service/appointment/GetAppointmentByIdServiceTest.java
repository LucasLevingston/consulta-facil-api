package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.AppointmentResponseDTO;
import com.saudefacil.api.dto.appointment.ProfessionalAddressDTO;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.*;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.enums.Specialty;
import com.saudefacil.domain.enums.UserRole;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GetAppointmentByIdServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    OwnershipValidator ownershipValidator;

    @Mock
    AppointmentMapper mapper;

    @Mock
    AppointmentProfessionalAddressMapper addressMapper;

    GetAppointmentByIdService service;
    Appointment appointment;

    @BeforeEach
    void setUp() {
        appointment = createMockAppointment("appt-1");
        service = new GetAppointmentByIdService(appointmentRepository, ownershipValidator, mapper, addressMapper);
        doNothing().when(ownershipValidator).verifyAppointmentAccess(any(), anyString());
    }

    @Test
    void execute_validAppointmentAndUser_returnsDTO() {
        // Given
        String appointmentId = "appt-1";
        String userId = "u-1";
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder()
                .id("appt-1")
                .patientName("João")
                .professionalName("Dra. Ana")
                .status(AppointmentStatus.CONFIRMED)
                .build();

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        AppointmentResponseDTO result = service.execute(appointmentId, userId);

        // Then
        assertThat(result).isEqualTo(dto);
        verify(appointmentRepository).findById(appointmentId);
        verify(ownershipValidator).verifyAppointmentAccess(appointment, userId);
        verify(mapper).toResponseDTO(appointment);
    }

    @Test
    void execute_appointmentNotFound_throwsResourceNotFoundException() {
        // Given
        String appointmentId = "non-existent";
        String userId = "u-1";

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment")
                .hasMessageContaining("non-existent");

        verify(appointmentRepository).findById(appointmentId);
    }

    @Test
    void execute_ownershipValidationFails_throwsAccessDeniedException() {
        // Given
        String appointmentId = "appt-1";
        String userId = "u-999";

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        doThrow(new AccessDeniedException("Access denied"))
                .when(ownershipValidator).verifyAppointmentAccess(appointment, userId);

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, userId))
                .isInstanceOf(AccessDeniedException.class);

        verify(appointmentRepository).findById(appointmentId);
        verify(ownershipValidator).verifyAppointmentAccess(appointment, userId);
    }

    @Test
    void execute_passesCorrectAppointmentIdToRepository() {
        // Given
        String appointmentId = "specific-id";
        String userId = "u-1";
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id(appointmentId).build();

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        service.execute(appointmentId, userId);

        // Then
        verify(appointmentRepository).findById(appointmentId);
    }

    @Test
    void execute_passesCorrectUserIdToValidator() {
        // Given
        String appointmentId = "appt-1";
        String userId = "specific-user";
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id(appointmentId).build();

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);

        // When
        service.execute(appointmentId, userId);

        // Then
        verify(ownershipValidator).verifyAppointmentAccess(appointment, userId);
    }

    @Test
    void execute_addressAllowed_includesProfessionalAddress() {
        String userId = "u-1";
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id("appt-1").build();
        ProfessionalAddressDTO address = ProfessionalAddressDTO.builder().address("Rua Exemplo").build();

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);
        when(ownershipValidator.canViewProfessionalAddress(appointment, userId)).thenReturn(true);
        when(addressMapper.toDTO(appointment.getProfessional())).thenReturn(address);

        AppointmentResponseDTO result = service.execute("appt-1", userId);

        assertThat(result.getProfessionalAddress()).isEqualTo(address);
    }

    @Test
    void execute_addressNotAllowed_omitsProfessionalAddress() {
        String userId = "u-1";
        AppointmentResponseDTO dto = AppointmentResponseDTO.builder().id("appt-1").build();

        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(mapper.toResponseDTO(appointment)).thenReturn(dto);
        when(ownershipValidator.canViewProfessionalAddress(appointment, userId)).thenReturn(false);

        AppointmentResponseDTO result = service.execute("appt-1", userId);

        assertThat(result.getProfessionalAddress()).isNull();
        verify(addressMapper, never()).toDTO(any());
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
