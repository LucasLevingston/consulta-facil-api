package com.consultafacil.application.service.appointment;

import com.consultafacil.api.dto.appointment.AppointmentResponseDTO;
import com.consultafacil.core.exception.ResourceNotFoundException;
import com.consultafacil.core.security.OwnershipValidator;
import com.consultafacil.domain.entity.*;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.enums.Specialty;
import com.consultafacil.domain.enums.UserRole;
import com.consultafacil.domain.port.out.appointment.AppointmentNotificationPort;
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
class ConfirmAppointmentServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock AppointmentNotificationPort appointmentNotification;
    @Mock OwnershipValidator ownershipValidator;

    ConfirmAppointmentService service;

    @BeforeEach
    void setUp() {
        service = new ConfirmAppointmentService(appointmentRepository, appointmentNotification, ownershipValidator, new AppointmentMapper());
    }

    @Test
    void confirm_validScheduledAppointment_setsStatusConfirmed() {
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
        appointment.setStatus(AppointmentStatus.PENDING);
        appointment.setScheduledAt(LocalDateTime.now().plusHours(1));

        when(appointmentRepository.findById(appointmentId)).thenReturn(Optional.of(appointment));
        doNothing().when(ownershipValidator).verifyProfessionalOwnership(any(), any());
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(inv -> inv.getArgument(0));
        doNothing().when(appointmentNotification).notifyConfirmed(any());

        AppointmentResponseDTO result = service.confirm(appointmentId, professionalUserId);

        assertThat(result).isNotNull();
        assertThat(appointment.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
        verify(appointmentRepository, times(1)).save(appointment);
        verify(appointmentNotification, times(1)).notifyConfirmed(appointment);
        verify(ownershipValidator, times(1)).verifyProfessionalOwnership(appointment, professionalUserId);
    }

    @Test
    void confirm_appointmentNotFound_throwsResourceNotFound() {
        when(appointmentRepository.findById("appt-not-found")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirm("appt-not-found", "u-prof-1"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Appointment");
    }
}
