package com.saudefacil.application.service.appointment;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProfessionalSchedule;
import com.saudefacil.domain.entity.ProfessionalService;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentAvailabilityValidatorTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ProfessionalScheduleRepositoryPort scheduleRepository;

    AppointmentAvailabilityValidator validator;

    // 12:00Z is 09:00 in Fortaleza, on a Monday
    private final LocalDateTime monday = LocalDateTime.of(2030, 1, 7, 0, 0);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2030-01-07T12:00:00Z"), ZoneId.of("America/Fortaleza"));
        validator = new AppointmentAvailabilityValidator(
                appointmentRepository, scheduleRepository, new AppointmentDurationProvider(), clock);
    }

    private BookingSlot slot(LocalDateTime start, Integer minutes, String ignored) {
        return new BookingSlot("prof-1", start, minutes, ignored);
    }

    private Appointment booked(LocalDateTime start, AppointmentStatus status) {
        return Appointment.builder().id("a-1").scheduledAt(start).status(status)
                .service(ProfessionalService.builder().durationMinutes(60).build()).build();
    }

    private void existing(Appointment... appointments) {
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(eq("prof-1"), any(), any()))
                .thenReturn(List.of(appointments));
    }

    private ProfessionalSchedule mondaySchedule(boolean active) {
        return ProfessionalSchedule.builder().dayOfWeek("MONDAY").startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(12, 0)).consultationDurationMinutes(45).isActive(active).build();
    }

    @Test
    void rejectsPastInBusinessZone() {
        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(8), 30, null)))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("future");
    }

    @Test
    void acceptsLocalTimeLaterThanBusinessNowAndLocksTheAgenda() {
        assertThat(validator.validate(slot(monday.withHour(10), null, null))).isEqualTo(30);

        verify(appointmentRepository).lockProfessionalAgenda("prof-1");
    }

    @Test
    void rejectsOverlapByDuration() {
        existing(booked(monday.withHour(10), AppointmentStatus.CONFIRMED));

        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(10).withMinute(30), 30, null)))
                .hasMessageContaining("already has an appointment");
        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(9).withMinute(45), 30, null)))
                .hasMessageContaining("already has an appointment");
    }

    @Test
    void allowsAdjacentCancelledAndIgnoredAppointments() {
        existing(booked(monday.withHour(10), AppointmentStatus.CONFIRMED));
        assertThat(validator.validate(slot(monday.withHour(11), 30, null))).isEqualTo(30);
        assertThat(validator.validate(slot(monday.withHour(10), 30, "a-1"))).isEqualTo(30);

        existing(booked(monday.withHour(10), AppointmentStatus.CANCELED));
        assertThat(validator.validate(slot(monday.withHour(10), 30, null))).isEqualTo(30);
    }

    @Test
    void respectsConfiguredSchedule() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(mondaySchedule(true)));

        assertThat(validator.validate(slot(monday.withHour(11), null, null))).isEqualTo(45);
        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(11).withMinute(30), null, null)))
                .hasMessageContaining("working hours");
        assertThatThrownBy(() -> validator.validate(slot(monday.plusDays(1).withHour(10), null, null)))
                .hasMessageContaining("working hours");
    }

    private void patientAppointments(Appointment... appointments) {
        when(appointmentRepository.findByPatientIdAndScheduledAtBetween(eq("pat-1"), any(), any()))
                .thenReturn(List.of(appointments));
    }

    @Test
    void rejectsPatientBookingOverlappingAnotherProfessional() {
        patientAppointments(booked(monday.withHour(10), AppointmentStatus.CONFIRMED));

        assertThatThrownBy(() -> validator.assertPatientFree("pat-1", monday.withHour(10).withMinute(30), 30, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Patient already has an appointment");
    }

    @Test
    void allowsPatientAdjacentCancelledOrMovedAppointment() {
        patientAppointments(booked(monday.withHour(10), AppointmentStatus.CONFIRMED));
        validator.assertPatientFree("pat-1", monday.withHour(11), 30, null);
        validator.assertPatientFree("pat-1", monday.withHour(10), 30, "a-1");

        patientAppointments(booked(monday.withHour(10), AppointmentStatus.CANCELED));
        validator.assertPatientFree("pat-1", monday.withHour(10), 30, null);
    }

    @Test
    void rejectsPatientOverlapWhenNewSlotStartsEarlierAndCoversExisting() {
        patientAppointments(booked(monday.withHour(10), AppointmentStatus.PENDING));

        assertThatThrownBy(() -> validator.assertPatientFree("pat-1", monday.withHour(9).withMinute(45), 30, null))
                .hasMessageContaining("Patient already has an appointment");
    }

    @Test
    void rejectsInactiveScheduleDay() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(mondaySchedule(false)));

        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(10), 30, null)))
                .hasMessageContaining("working hours");
    }

    private ProfessionalSchedule mondayScheduleWithBreak(int breakMinutes) {
        return ProfessionalSchedule.builder().dayOfWeek("MONDAY").startTime(LocalTime.of(8, 0))
                .endTime(LocalTime.of(12, 0)).consultationDurationMinutes(45)
                .breakBetweenConsultationsMinutes(breakMinutes).isActive(true).build();
    }

    @Test
    void breakAfterExistingAppointmentBlocksNewSlotInsideIt() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(mondayScheduleWithBreak(15)));
        // existing 10:00-11:00 (60 min) + 15 min break => busy until 11:15
        existing(booked(monday.withHour(10), AppointmentStatus.CONFIRMED));

        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(11), 45, null)))
                .hasMessageContaining("already has an appointment");
        assertThat(validator.validate(slot(monday.withHour(11).withMinute(15), 45, null))).isEqualTo(45);
    }

    @Test
    void breakAfterNewAppointmentBlocksExistingStartingInsideIt() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(mondayScheduleWithBreak(15)));
        // new 10:00 + 45 min => ends 10:45, break until 11:00; existing starts 10:50
        existing(booked(monday.withHour(10).withMinute(50), AppointmentStatus.PENDING));

        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(10), 45, null)))
                .hasMessageContaining("already has an appointment");
    }

    @Test
    void zeroBreakKeepsAdjacentSlotsAllowed() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(mondayScheduleWithBreak(0)));
        existing(booked(monday.withHour(10), AppointmentStatus.CONFIRMED));

        assertThat(validator.validate(slot(monday.withHour(11), 45, null))).isEqualTo(45);
    }
}
