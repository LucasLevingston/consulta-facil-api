package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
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

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CompleteAppointmentServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock OwnershipValidator ownershipValidator;

    CompleteAppointmentService service;

    @BeforeEach
    void setUp() {
        service = new CompleteAppointmentService(appointmentRepository, ownershipValidator, new AppointmentMapper());
    }

    @Test
    void complete_validInProgressAppointment_setsStatusCompleted() {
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
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        appointment.setScheduledAt(LocalDateTime.now().plusHours(1));
        appointment.setCalledAt(LocalDateTime.now());

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        doNothing().when(ownershipValidator).verifyProfessionalOwnership(any(), any());
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));

        AppointmentResponseDTO result = service.complete(appointmentId, professionalUserId);

        assertThat(result).isNotNull();
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.COMPLETED);
        verify(appointmentRepository, times(1)).save(appointment);
        verify(ownershipValidator, times(1)).verifyProfessionalOwnership(appointment, professionalUserId);
    }

    @Test
    void complete_appointmentNotFound_throwsResourceNotFound() {
        String appointmentId = "appt-not-found";

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.complete(appointmentId, "u-prof-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment");
    }
}
