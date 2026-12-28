package com.consultafacil.application.service.examrequest;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.ExamLabHours;
import com.consultafacil.domain.port.out.examlab.ExamLabHoursRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** The requested time must be in the future and be one of the slots the lab offers that weekday. */
@Component
@RequiredArgsConstructor
public class ExamSlotValidator {

    private final ExamLabHoursRepositoryPort examLabHoursRepository;
    private final Clock clock;

    public void validate(String examLabId, LocalDate date, LocalTime time) {
        if (!date.atTime(time).isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("Exam must be scheduled in the future");
        }
        boolean offered = examLabHoursRepository
                .findByExamLabIdAndDayOfWeek(examLabId, date.getDayOfWeek().name())
                .filter(hours -> Boolean.TRUE.equals(hours.getIsOpen()))
                .map(hours -> isSlot(hours, time))
                .orElse(false);
        if (!offered) {
            throw new BadRequestException("The lab does not offer this time slot");
        }
    }

    private boolean isSlot(ExamLabHours hours, LocalTime time) {
        int sinceOpening = time.toSecondOfDay() - hours.getOpenTime().toSecondOfDay();
        int slotSeconds = hours.getSlotDurationMinutes() * 60;
        return sinceOpening >= 0 && time.isBefore(hours.getCloseTime())
                && slotSeconds > 0 && sinceOpening % slotSeconds == 0;
    }
}
