package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.api.dto.appointment.SetModalityDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentModality;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SetAppointmentModalityServiceTest {

    @Mock
    AppointmentRepositoryPort appointmentRepository;

    @Mock
    ProfessionalProfileRepositoryPort professionalProfileRepository;

    SetAppointmentModalityService service;
    ProfessionalProfile professional;
    Appointment appointment;

    @BeforeEach
    void setUp() {
        service = new SetAppointmentModalityService(appointmentRepository, professionalProfileRepository);
        professional = createMockProfessional("prof-1", "u-2");
        appointment = createMockAppointment("appt-1", professional);

        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_validAppointmentChangeToOnline_setsModalityAndMeetLink() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-2";
        String meetLink = "https://meet.google.com/abc";
        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);
        dto.setMeetLink(meetLink);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When
        AppointmentResponseDTO result = service.execute(appointmentId, professionalUserId, dto);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(appointmentId);
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void execute_changeToInPerson_clearsMeetLink() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-2";
        appointment.setModality(AppointmentModality.ONLINE);
        appointment.setMeetLink("https://meet.google.com/abc");

        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.IN_PERSON);
        dto.setMeetLink(null);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When
        service.execute(appointmentId, professionalUserId, dto);

        // Then
        assertThat(appointment.getModality()).isEqualTo(AppointmentModality.IN_PERSON);
        assertThat(appointment.getMeetLink()).isNull();
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void execute_professionalNotFound_throwsResourceNotFoundException() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "non-existent";
        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile")
                .hasMessageContaining("non-existent");
    }

    @Test
    void execute_appointmentNotFound_throwsResourceNotFoundException() {
        // Given
        String appointmentId = "non-existent";
        String professionalUserId = "u-2";
        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId, dto))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment")
                .hasMessageContaining("non-existent");
    }

    @Test
    void execute_appointmentNotOwnedByProfessional_throwsBadRequestException() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-other";
        ProfessionalProfile otherProfessional = createMockProfessional("prof-other", "u-other");

        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(otherProfessional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId, dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong to this professional");
    }

    @Test
    void execute_appointmentCanceled_throwsBadRequestException() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-2";
        appointment.setStatus(AppointmentStatus.CANCELED);

        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId, dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot change modality of a finished appointment");
    }

    @Test
    void execute_appointmentCompleted_throwsBadRequestException() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-2";
        appointment.setStatus(AppointmentStatus.COMPLETED);

        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When & Then
        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId, dto))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot change modality of a finished appointment");
    }

    @Test
    void execute_onlineWithoutMeetLink_doesNotSetMeetLink() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-2";
        appointment.setModality(AppointmentModality.IN_PERSON);
        appointment.setMeetLink(null);

        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);
        dto.setMeetLink(null);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When
        service.execute(appointmentId, professionalUserId, dto);

        // Then
        assertThat(appointment.getModality()).isEqualTo(AppointmentModality.ONLINE);
        assertThat(appointment.getMeetLink()).isNull();
        verify(appointmentRepository).save(appointment);
    }

    @Test
    void execute_confirmedAppointment_succeeds() {
        // Given
        String appointmentId = "appt-1";
        String professionalUserId = "u-2";
        appointment.setStatus(AppointmentStatus.CONFIRMED);

        SetModalityDTO dto = new SetModalityDTO();
        dto.setModality(AppointmentModality.ONLINE);
        dto.setMeetLink("https://meet.example.com");

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        // When
        AppointmentResponseDTO result = service.execute(appointmentId, professionalUserId, dto);

        // Then
        assertThat(result).isNotNull();
        verify(appointmentRepository).save(appointment);
    }

    private ProfessionalProfile createMockProfessional(String id, String userId) {
        User profUser = User.builder()
                .id(userId)
                .email("prof@email.com")
                .name("Dr. Silva")
                .password("x")
                .role(UserRole.PROFESSIONAL)
                .build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId(id);
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);
        return professional;
    }

    private Appointment createMockAppointment(String id, ProfessionalProfile professional) {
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

        Appointment appointment = new Appointment();
        appointment.setId(id);
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointment.setScheduledAt(LocalDateTime.now().plusDays(5));
        appointment.setModality(AppointmentModality.IN_PERSON);

        return appointment;
    }
}
