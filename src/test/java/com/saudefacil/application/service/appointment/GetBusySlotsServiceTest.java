package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.BusySlotDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetBusySlotsServiceTest {

    @Mock AppointmentRepositoryPort appointmentRepository;
    @Mock ProfessionalScheduleRepositoryPort scheduleRepository;

    GetBusySlotsService service;

    private final LocalDate day = LocalDate.of(2030, 1, 7);

    @BeforeEach
    void setUp() {
        service = new GetBusySlotsService(appointmentRepository, scheduleRepository,
                new AppointmentDurationProvider());
    }

    private Appointment at(int hour, AppointmentStatus status, Integer minutes) {
        return Appointment.builder().scheduledAt(day.atTime(hour, 0)).status(status)
                .durationMinutes(minutes).build();
    }

    @Test
    void returnsOnlyOccupiedSlotsSorted() {
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(eq("prof-1"), any(), any()))
                .thenReturn(List.of(at(15, AppointmentStatus.PENDING, null),
                        at(9, AppointmentStatus.CONFIRMED, 60),
                        at(10, AppointmentStatus.CANCELED, 30)));

        assertThat(service.execute("prof-1", day, null)).containsExactly(
                new BusySlotDTO(day.atTime(9, 0), 60),
                new BusySlotDTO(day.atTime(15, 0), 30));
    }

    @Test
    void rejectsInvalidRange() {
        assertThatThrownBy(() -> service.execute("prof-1", day, day.minusDays(1)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.execute("prof-1", day, day.plusDays(63)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void busySlotCoversTheBreakThatFollowsTheConsultation() {
        when(scheduleRepository.findByProfessionalId("prof-1")).thenReturn(List.of(
                com.saudefacil.domain.entity.ProfessionalSchedule.builder().dayOfWeek("MONDAY")
                        .startTime(java.time.LocalTime.of(8, 0)).endTime(java.time.LocalTime.of(12, 0))
                        .consultationDurationMinutes(30).breakBetweenConsultationsMinutes(10).isActive(true).build()));
        when(appointmentRepository.findByProfessionalIdAndScheduledAtBetween(eq("prof-1"), any(), any()))
                .thenReturn(List.of(at(9, AppointmentStatus.CONFIRMED, 60)));

        assertThat(service.execute("prof-1", day, null))
                .containsExactly(new BusySlotDTO(day.atTime(9, 0), 70));
    }
}
