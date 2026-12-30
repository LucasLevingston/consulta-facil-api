package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.schedule.CreateClinicWorkingHoursDTO;
import com.saudefacil.core.exception.BadRequestException;

import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Rejects working-hours input that would store bad data: unknown days, repeated days,
 * missing times and closing times that are not after the opening time.
 * A day is accepted as a DayOfWeek name (MONDAY..SUNDAY) or as an ISO number 1..7,
 * the two forms already used by clients and stored rows.
 */
final class ClinicWorkingHoursRequestValidator {

    private ClinicWorkingHoursRequestValidator() {
    }

    static void validate(List<CreateClinicWorkingHoursDTO> dtos) {
        if (dtos == null) {
            throw new BadRequestException("Working hours list is required");
        }
        Set<String> seenDays = new HashSet<>();
        for (CreateClinicWorkingHoursDTO dto : dtos) {
            if (dto == null) {
                throw new BadRequestException("Working hours entry must not be null");
            }
            String day = dto.getDayOfWeek();
            String dayName = dayName(day);
            if (dayName == null) {
                throw new BadRequestException("dayOfWeek must be a day name (MONDAY..SUNDAY) or a number 1..7");
            }
            if (!seenDays.add(dayName)) {
                throw new BadRequestException("dayOfWeek " + day + " is repeated");
            }
            if (dto.getOpenTime() == null || dto.getCloseTime() == null) {
                throw new BadRequestException("openTime and closeTime are required for " + day);
            }
            if (!dto.getOpenTime().isBefore(dto.getCloseTime())) {
                throw new BadRequestException("openTime must be before closeTime for " + day);
            }
        }
    }

    private static String dayName(String day) {
        if (day == null) {
            return null;
        }
        if (day.matches("[1-7]")) {
            return DayOfWeek.of(Integer.parseInt(day)).name();
        }
        try {
            return DayOfWeek.valueOf(day).name();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
