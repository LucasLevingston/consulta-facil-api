package com.saudefacil.application.service.appointment;

import com.saudefacil.application.port.in.command.RescheduleAppointmentCommand;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.core.security.OwnershipValidator;
import com.saudefacil.domain.entity.*;
import com.saudefacil.domain.enums.*;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import com.saudefacil.domain.enums.Specialty;

import java.time.LocalDateTime;
import java.util.Optional;
import com.saudefacil.domain.enums.Specialty;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import com.saudefacil.domain.enums.Specialty;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RescheduleAppointmentServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock OwnershipValidator ownershipValidator;
    @Mock AppointmentAvailabilityValidator availabilityValidator;
    @Mock com.saudefacil.domain.port.out.appointment.AppointmentNotificationPort appointmentNotification;
    @Mock com.saudefacil.application.service.subscription.ProfessionalMonthlyAppointmentLimitGuard appointmentLimitGuard;
    @Mock com.saudefacil.domain.port.out.patient.PatientProfileRepositoryPort patientProfileRepository;
    @InjectMocks RescheduleAppointmentService service;

    Appointment appointment;
    PatientProfile patient;
    LocalDateTime newDate = LocalDateTime.now().plusDays(5);

    @BeforeEach
    void setUp() {
        User pUser = User.builder().id("u-1").email("p@e.com").name("João").password("x").role(UserRole.PATIENT).build();
        PatientProfile patient = new PatientProfile(); patient.setId("pp-1"); patient.setUser(pUser);
        this.patient = patient;
        User dUser = User.builder().id("u-2").email("d@e.com").name("Dra.Ana").password("x").role(UserRole.PROFESSIONAL).build();
        ProfessionalProfile prof = new ProfessionalProfile(); prof.setId("pr-1"); prof.setUser(dUser); prof.setSpecialty(Specialty.CARDIOLOGIA);

        appointment = Appointment.schedule(patient, prof, LocalDateTime.now().plusDays(1),
                "Consulta", null, AppointmentModality.IN_PERSON, null, null, null);
        appointment.setId("appt-1");

        doNothing().when(ownershipValidator).verifyAppointmentAccess(any(), any());
        when(patientProfileRepository.findByUserIdForUpdate("u-1")).thenReturn(Optional.of(patient));
        when(appointmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test void execute_validReschedule_updatesDate() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        var result = service.execute(new RescheduleAppointmentCommand("appt-1", "u-1", newDate, "Novo motivo"));

        assertThat(result.getScheduledAt()).isEqualTo(newDate);
    }

    @Test void execute_conflictingSlot_throwsBadRequest() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        when(availabilityValidator.validate(any())).thenThrow(
                new BadRequestException("Professional already has an appointment scheduled at this time"));

        assertThatThrownBy(() -> service.execute(new RescheduleAppointmentCommand("appt-1", "u-1", newDate, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already has an appointment");
    }

    @Test void execute_locksPatientRowBeforeCheckingProfessionalAgenda() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        service.execute(new RescheduleAppointmentCommand("appt-1", "u-1", newDate, "novo motivo"));
        org.mockito.InOrder order = inOrder(patientProfileRepository, availabilityValidator);
        order.verify(patientProfileRepository).findByUserIdForUpdate("u-1");
        order.verify(availabilityValidator).validate(any());
    }

    @Test void execute_notFound_throwsResourceNotFound() {
        when(appointmentRepository.findById("bad")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new RescheduleAppointmentCommand("bad", "u-1", newDate, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test void execute_validReschedule_notifiesBothParties() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        service.execute(new RescheduleAppointmentCommand("appt-1", "u-1", newDate, null));

        org.mockito.Mockito.verify(appointmentNotification).notifyRescheduled(appointment);
    }

    @Test void execute_checksMonthlyLimitForTheNewDate() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));

        service.execute(new RescheduleAppointmentCommand("appt-1", "u-1", newDate, null));

        org.mockito.Mockito.verify(appointmentLimitGuard)
                .ensureCanReschedule(appointment.getProfessional(), appointment, newDate);
    }

    @Test void execute_monthlyLimitReached_doesNotSaveNorNotify() {
        when(appointmentRepository.findById("appt-1")).thenReturn(Optional.of(appointment));
        doThrow(new com.saudefacil.domain.exception.MonthlyAppointmentLimitExceededException(15))
                .when(appointmentLimitGuard).ensureCanReschedule(any(), any(), any());

        assertThatThrownBy(() -> service.execute(new RescheduleAppointmentCommand("appt-1", "u-1", newDate, null)))
                .isInstanceOf(com.saudefacil.domain.exception.MonthlyAppointmentLimitExceededException.class);
        org.mockito.Mockito.verify(appointmentRepository, never()).save(any());
        org.mockito.Mockito.verify(appointmentNotification, never()).notifyRescheduled(any());
    }
}
