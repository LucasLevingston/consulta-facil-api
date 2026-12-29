package com.saudefacil.application.service.appointment;

import com.saudefacil.api.dto.appointment.BusySlotDTO;
import com.saudefacil.application.port.in.appointment.GetBusySlotsUseCase;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Appointment;
import com.saudefacil.domain.entity.ProfessionalSchedule;
import com.saudefacil.domain.enums.AppointmentStatus;
import com.saudefacil.domain.port.out.appointment.AppointmentRepositoryPort;
import com.saudefacil.domain.port.out.professional.schedule.ProfessionalScheduleRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class GetBusySlotsService implements GetBusySlotsUseCase {

    private final AppointmentRepositoryPort appointmentRepository;
    private final ProfessionalScheduleRepositoryPort scheduleRepository;
    private final AppointmentDurationProvider durationProvider;

    @Override
    @Transactional(readOnly = true)
    public List<BusySlotDTO> execute(String professionalId, LocalDate from, LocalDate to) {
        LocalDate last = to != null ? to : from;
        if (last.isBefore(from) || ChronoUnit.DAYS.between(from, last) > AppointmentConstants.MAX_BUSY_RANGE_DAYS) {
            throw new BadRequestException("Invalid date range: at most "
                    + AppointmentConstants.MAX_BUSY_RANGE_DAYS + " days");
        }
        List<ProfessionalSchedule> schedules = scheduleRepository.findByProfessionalId(professionalId);
        LocalDateTime end = last.plusDays(1).atStartOfDay();

        return appointmentRepository
                .findByProfessionalIdAndScheduledAtBetween(professionalId, from.atStartOfDay(), end)
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELED)
                .filter(a -> a.getScheduledAt().isBefore(end))
                .sorted(Comparator.comparing(Appointment::getScheduledAt))
                .map(a -> new BusySlotDTO(a.getScheduledAt(), durationProvider.resolve(a, schedules)
                        + durationProvider.resolveBreak(a.getScheduledAt(), schedules)))
                .toList();
    }
}
