package com.consultafacil.application.service.appointment;

import java.time.Clock;
import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.domain.entity.*;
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

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CallNextPatientServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;

    CallNextPatientService service;

    @BeforeEach
    void setUp() {
        service = new CallNextPatientService(appointmentRepository, professionalProfileRepository,
                Clock.systemDefaultZone());
    }

    @Test
    void callNext_validCheckedInAppointment_setsStatusInProgress() {
        String appointmentId = "appt-1";
        String professionalUserId = "u-prof-1";

        User patientUser = User.builder().id("u-pat-1").email("p@email.com").name("Patient").password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder().id("u-prof-1").email("dr@email.com").name("Dr. Silva").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CLINICA_GERAL);

        Appointment appointment = new Appointment();
        appointment.setId(appointmentId);
        appointment.setPatient(patient);
        appointment.setProfessional(professional);
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        appointment.setScheduledAt(LocalDateTime.now().plusHours(1));
        appointment.setCheckedInAt(LocalDateTime.now());

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        AppointmentResponseDTO result = service.execute(appointmentId, professionalUserId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(appointmentId);
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.IN_PROGRESS);
        assertThat(appointment.getCalledAt()).isNotNull();
        verify(appointmentRepository, times(1)).save(appointment);
    }

    @Test
    void callNext_professionalNotFound_throwsResourceNotFound() {
        String professionalUserId = "u-prof-not-found";

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute("appt-1", professionalUserId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("ProfessionalProfile");
    }

    @Test
    void callNext_appointmentNotFound_throwsResourceNotFound() {
        String professionalUserId = "u-prof-1";
        String appointmentId = "appt-not-found";

        User profUser = User.builder().id(professionalUserId).email("dr@email.com").name("Dr. Silva").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment");
    }

    @Test
    void callNext_appointmentBelongsToDifferentProfessional_throwsBadRequest() {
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

        User otherProfUser = User.builder().id("u-prof-2").email("other@email.com").name("Dr. Other").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile otherProfessional = new ProfessionalProfile();
        otherProfessional.setId("prof-2");
        otherProfessional.setUser(otherProfUser);

        Appointment appointment = new Appointment();
        appointment.setId(appointmentId);
        appointment.setPatient(patient);
        appointment.setProfessional(otherProfessional);
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        appointment.setScheduledAt(LocalDateTime.now().plusHours(1));

        when(professionalProfileRepository.findByUserId(professionalUserId)).thenReturn(Optional.of(professional));
        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> service.execute(appointmentId, professionalUserId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not belong to this professional");
    }
}
