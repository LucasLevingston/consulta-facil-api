package com.saudefacil.application.service.appointment;

import com.saudefacil.application.observability.BusinessMetrics;
import com.saudefacil.application.service.subscription.ProfessionalMonthlyAppointmentLimitGuard;
import com.saudefacil.application.port.in.command.ScheduleAppointmentCommand;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.*;
import com.saudefacil.domain.enums.*;
import com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.profile.ProfessionalProfileRepositoryPort;
import com.saudefacil.domain.port.out.professional.service.ProfessionalServiceRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ScheduleAppointmentServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ProfessionalMonthlyAppointmentLimitGuard appointmentLimitGuard;
    @Mock PatientProfileRepositoryPort patientProfileRepository;
    @Mock ProfessionalProfileRepositoryPort professionalProfileRepository;
    @Mock ProfessionalServiceRepositoryPort professionalServiceRepository;
    @Mock AppointmentNotificationPort appointmentNotification;
    @Mock AppointmentCheckoutInitiator checkoutInitiator;
    @Mock BusinessMetrics businessMetrics;
    @Mock AppointmentAvailabilityValidator availabilityValidator;

    ScheduleAppointmentService service;

    PatientProfile patient;
    ProfessionalProfile professional;

    @BeforeEach
    void setUp() {
        User patientUser = User.builder().id("u-1").email("p@email.com").name("João").password("x").role(UserRole.PATIENT).build();
        patient = new PatientProfile();
        patient.setId("pp-1");
        patient.setUser(patientUser);

        User profUser = User.builder().id("u-2").email("dr@email.com").name("Dra. Ana").password("x").role(UserRole.PROFESSIONAL).build();
        professional = new ProfessionalProfile();
        professional.setId("prof-1");
        professional.setUser(profUser);
        professional.setSpecialty(Specialty.CARDIOLOGIA);

        professional.setStatus(ProfessionalProfileStatus.ACTIVE);
        service = new ScheduleAppointmentService(new AppointmentBookingService(appointmentRepository,
                patientProfileRepository, professionalProfileRepository, professionalServiceRepository,
                appointmentNotification, availabilityValidator, businessMetrics, new AppointmentMapper(),
                appointmentLimitGuard),
                checkoutInitiator);

        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    ScheduleAppointmentCommand scheduleCmd(String serviceId) {
        return new ScheduleAppointmentCommand(
                "u-1", "prof-1", LocalDateTime.now().plusDays(1),
                "Dor de cabeça", null, AppointmentModality.IN_PERSON,
                serviceId, null);
    }

    @Test
    void schedule_serviceRequiresConsultation_throwsBadRequest() {
        com.saudefacil.domain.entity.ProfessionalService consultationService =
                com.saudefacil.domain.entity.ProfessionalService.builder()
                .id("svc-1").name("Limpeza de pele").price(BigDecimal.valueOf(200))
                .durationMinutes(60).requiresConsultation(true).active(true).professional(professional).build();

        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
        when(professionalServiceRepository.findById("svc-1")).thenReturn(Optional.of(consultationService));

        assertThatThrownBy(() -> service.execute(scheduleCmd("svc-1")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("prior consultation");
    }

    @Test
    void schedule_directService_doesNotThrow() {
        com.saudefacil.domain.entity.ProfessionalService directService =
                com.saudefacil.domain.entity.ProfessionalService.builder()
                .id("svc-2").name("Retorno").price(BigDecimal.valueOf(100))
                .durationMinutes(30).requiresConsultation(false).active(true).professional(professional).build();

        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
        when(professionalServiceRepository.findById("svc-2")).thenReturn(Optional.of(directService));
        when(appointmentRepository.save(any())).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId("appt-new");
            return a;
        });

        var result = service.execute(scheduleCmd("svc-2"));

        assertThat(result).isNotNull();
        assertThat(result.getServiceId()).isEqualTo("svc-2");
    }

    @Test
    void schedule_serviceNotFound_throwsNotFound() {
        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
        when(professionalServiceRepository.findById("svc-bad")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(scheduleCmd("svc-bad")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void schedule_professionalNotActive_throwsBadRequest() {
        professional.setStatus(ProfessionalProfileStatus.PENDING_REVIEW);
        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));

        assertThatThrownBy(() -> service.execute(scheduleCmd(null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not accepting");
    }

    @Test
    void schedule_serviceOfAnotherProfessionalOrInactive_throwsBadRequest() {
        ProfessionalProfile other = new ProfessionalProfile();
        other.setId("prof-2");
        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
        when(professionalServiceRepository.findById("foreign")).thenReturn(Optional.of(
                com.saudefacil.domain.entity.ProfessionalService.builder()
                        .id("foreign").professional(other).build()));
        when(professionalServiceRepository.findById("inactive")).thenReturn(Optional.of(
                com.saudefacil.domain.entity.ProfessionalService.builder()
                        .id("inactive").professional(professional).active(false).build()));

        assertThatThrownBy(() -> service.execute(scheduleCmd("foreign")))
                .hasMessageContaining("does not belong");
        assertThatThrownBy(() -> service.execute(scheduleCmd("inactive")))
                .hasMessageContaining("no longer available");
    }

    @Test
    void schedule_locksPatientRowBeforeProfessionalAgenda() {
        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(professionalProfileRepository.findById("prof-1")).thenReturn(Optional.of(professional));
        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        service.execute(scheduleCmd(null));

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(patientProfileRepository, availabilityValidator);
        order.verify(patientProfileRepository).findByUserIdForUpdate("u-1");
        order.verify(availabilityValidator).validate(any());
        verify(patientProfileRepository, never()).findByUserId(anyString());
    }
}
