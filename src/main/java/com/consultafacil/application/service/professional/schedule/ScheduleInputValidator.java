package com.consultafacil.application.service.professional.schedule;

import com.consultafacil.api.dto.schedule.CreateProfessionalScheduleDTO;
import com.consultafacil.core.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.util.Arrays;

/** Rejects working hours that would break slot and overlap checks (same limits as the web form). */
@Component
public class ScheduleInputValidator {

    private static final int MIN_DURATION_MINUTES = 5;
    private static final int MAX_DURATION_MINUTES = 480;

    public void validate(CreateProfessionalScheduleDTO dto) {
        if (Arrays.stream(DayOfWeek.values()).noneMatch(d -> d.name().equals(dto.getDayOfWeek()))) {
            throw new BadRequestException("Invalid day of week: " + dto.getDayOfWeek());
        }
        if (dto.getStartTime() == null || dto.getEndTime() == null) {
            throw new BadRequestException("Start and end time are required");
        }
        if (!Boolean.FALSE.equals(dto.getIsActive()) && !dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BadRequestException("End time must be after start time");
        }
        Integer duration = dto.getConsultationDurationMinutes();
        if (duration != null && (duration < MIN_DURATION_MINUTES || duration > MAX_DURATION_MINUTES)) {
            throw new BadRequestException("Consultation duration must be between 5 and 480 minutes");
        }
        Integer pause = dto.getBreakBetweenConsultationsMinutes();
        if (pause != null && pause < 0) {
            throw new BadRequestException("Break between consultations cannot be negative");
        }
    }
}
