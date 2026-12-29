package com.saudefacil.application.service.appointment;

import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.ProfessionalSchedule;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class AppointmentAvailabilityValidator {

    private final AppointmentRepositoryPort appointmentRepository;
    private final ProfessionalScheduleRepositoryPort scheduleRepository;
    private final AppointmentDurationProvider durationProvider;
    private final Clock clock;

    /**
     * Must run inside the transaction that saves the appointment: it locks the professional's agenda
     * until commit, so two concurrent requests cannot both see the slot as free.
     *
     * @return the duration in minutes to store on the appointment
     */
    public int validate(BookingSlot slot) {
        if (!slot.start().isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("Appointment must be scheduled in the future");
        }
        appointmentRepository.lockProfessionalAgenda(slot.professionalId());

        List<ProfessionalSchedule> schedules = scheduleRepository.findByProfessionalId(slot.professionalId());
        int duration = durationProvider.resolve(slot.durationMinutes(), slot.start(), schedules);
        LocalDateTime end = slot.start().plusMinutes(duration);

        assertWithinSchedule(slot.start(), end, schedules);
        assertNoOverlap(slot, end, schedules);
        return duration;
    }

    /**
     * A patient cannot hold two appointments at the same time, even with different professionals.
     * Called right after {@link #validate} within the same transaction.
     */
    public void assertPatientFree(String patientId, LocalDateTime start, int durationMinutes,
                                  String ignoredAppointmentId) {
        LocalDateTime end = start.plusMinutes(durationMinutes);
        boolean overlaps = appointmentRepository
                .findByPatientIdAndScheduledAtBetween(patientId, start.minusDays(1), end)
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELED)
                .filter(a -> ignoredAppointmentId == null || !ignoredAppointmentId.equals(a.getId()))
                .anyMatch(a -> a.getScheduledAt().isBefore(end)
                        && start.isBefore(a.getScheduledAt().plusMinutes(durationProvider.resolve(a, List.of()))));
        if (overlaps) {
            throw new BadRequestException("Patient already has an appointment scheduled at this time");
        }
    }

    private void assertWithinSchedule(LocalDateTime start, LocalDateTime end,
                                      List<ProfessionalSchedule> schedules) {
        if (schedules.isEmpty()) {
            return;
        }
        boolean within = schedules.stream()
                .filter(s -> Boolean.TRUE.equals(s.getIsActive()))
                .filter(s -> start.getDayOfWeek().name().equalsIgnoreCase(s.getDayOfWeek()))
                .anyMatch(s -> !start.toLocalTime().isBefore(s.getStartTime())
                        && !end.isAfter(start.toLocalDate().atTime(s.getEndTime())));
        if (!within) {
            throw new BadRequestException("Time is outside the professional's working hours");
        }
    }

    /**
     * Each appointment blocks its duration plus the professional's break after it, and the new one
     * blocks its own break too, so a slot inside either break is a conflict.
     */
    private void assertNoOverlap(BookingSlot slot, LocalDateTime end, List<ProfessionalSchedule> schedules) {
        LocalDateTime newBlockedEnd = end.plusMinutes(durationProvider.resolveBreak(slot.start(), schedules));
        boolean overlaps = appointmentRepository
                .findByProfessionalIdAndScheduledAtBetween(slot.professionalId(), slot.start().minusDays(1), newBlockedEnd)
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELED)
                .filter(a -> !Objects.equals(a.getId(), slot.ignoredAppointmentId()) || a.getId() == null)
                .anyMatch(a -> a.getScheduledAt().isBefore(newBlockedEnd)
                        && slot.start().isBefore(a.getScheduledAt()
                                .plusMinutes(durationProvider.resolve(a, schedules))
                                .plusMinutes(durationProvider.resolveBreak(a.getScheduledAt(), schedules))));
        if (overlaps) {
            throw new BadRequestException("Professional already has an appointment scheduled at this time");
        }
    }
}
