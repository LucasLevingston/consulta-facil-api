package com.consultafacil.application.service.examrequest;

import com.consultafacil.core.exception.BadRequestException;
import com.consultafacil.domain.entity.ExamLabHours;
import com.consultafacil.domain.port.out.examlab.ExamLabHoursRepositoryPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExamSlotValidatorTest {

    // Monday 2026-06-15 09:10 in Fortaleza
    private final Clock clock = Clock.fixed(Instant.parse("2026-06-15T12:10:00Z"), ZoneId.of("America/Fortaleza"));
    private final ExamLabHoursRepositoryPort hoursRepository = mock(ExamLabHoursRepositoryPort.class);
    private final ExamSlotValidator validator = new ExamSlotValidator(hoursRepository, clock);
    private final LocalDate today = LocalDate.of(2026, 6, 15);

    private void labHours(boolean open) {
        when(hoursRepository.findByExamLabIdAndDayOfWeek("lab-1", "MONDAY")).thenReturn(Optional.of(
                ExamLabHours.builder().openTime(LocalTime.of(8, 0)).closeTime(LocalTime.of(12, 0))
                        .slotDurationMinutes(30).isOpen(open).build()));
    }

    @Test
    void acceptsAnOfferedFutureSlot() {
        labHours(true);

        assertThatCode(() -> validator.validate("lab-1", today, LocalTime.of(9, 30))).doesNotThrowAnyException();
    }

    @Test
    void rejectsPastOffGridAndOutOfHoursTimes() {
        labHours(true);

        for (LocalTime time : new LocalTime[] {LocalTime.of(9, 0), LocalTime.of(9, 45),
                LocalTime.of(12, 0), LocalTime.of(19, 30)}) {
            assertThatThrownBy(() -> validator.validate("lab-1", today, time))
                    .isInstanceOf(BadRequestException.class);
        }
    }

    @Test
    void rejectsClosedDayAndDayWithoutHours() {
        labHours(false);

        assertThatThrownBy(() -> validator.validate("lab-1", today, LocalTime.of(10, 0)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validate("lab-1", today.plusDays(1), LocalTime.of(10, 0)))
                .isInstanceOf(BadRequestException.class);
    }
}
