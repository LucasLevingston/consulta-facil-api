package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentModality;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GenerateMeetLinkServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;

    GenerateMeetLinkService service;

    @BeforeEach
    void setUp() {
        service = new GenerateMeetLinkService(appointmentRepository, professionalProfileRepository);
    }

    @Test
    void generateMeetLink_validOnlineAppointment_generatesAndSavesUrl() {
        String appointmentId = "appt-1";
        String professionalUserId = "u-prof-1";

        User patientUser = User.builder().id("u-pat-1").email("p@email.com").name("Patient").password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder().id(professionalUserId).email("dr@email.com").name("Dr. Silva").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CLINICA_GERAL);

        Appointment appointment = new Appointment();
        appointment.setId(appointmentId);
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setModality(AppointmentModality.ONLINE);
        appointment.setScheduledAt(LocalDateTime.now().plusHours(1));

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        AppointmentResponseDTO result = service.execute(appointmentId, professionalUserId);

        assertThat(result).isNotNull();
        assertThat(appointment.getMeetLink()).isNotNull();
        assertThat(appointment.getMeetLink()).contains("meet.google.com");
        verify(appointmentRepository, times(1)).save(appointment);
    }

    @Test
    void generateMeetLink_inPersonAppointment_throwsBadRequest() {
        String appointmentId = "appt-1";
        String professionalUserId = "u-prof-1";

        User patientUser = User.builder().id("u-pat-1").email("p@email.com").name("Patient").password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder().id(professionalUserId).email("dr@email.com").name("Dr. Silva").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);

        Appointment appointment = new Appointment();
        appointment.setId(appointmentId);
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setModality(AppointmentModality.IN_PERSON);
        appointment.setScheduledAt(LocalDateTime.now().plusHours(1));

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Cannot generate meet link for in-person appointment");
    }

    @Test
    void generateMeetLink_professionalNotFound_throwsResourceNotFound() {
        when(professionalProfileRepository.findByUserId("u-prof-not-found")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("appt-1", "u-prof-not-found"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile");
    }
}
