package com.consultafacil.application.service.appointment;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.Appointment;
import com.consultafacil.domain.entity.ProfessionalSchedule;
import com.consultafacil.domain.entity.ProfessionalService;
import com.consultafacil.domain.enums.AppointmentStatus;
import com.consultafacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.consultafacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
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

    @Test
    void rejectsInactiveScheduleDay() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(mondaySchedule(false)));

        assertThatThrownBy(() -> validator.validate(slot(monday.withHour(10), 30, null)))
                .hasMessageContaining("working hours");
    }
}
