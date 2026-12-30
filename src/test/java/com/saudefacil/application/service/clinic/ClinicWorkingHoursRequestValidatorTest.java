package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.schedule.CreateClinicWorkingHoursDTO;
import com.saudefacil.core.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClinicWorkingHoursRequestValidatorTest {

    private static CreateClinicWorkingHoursDTO day(String dayOfWeek, int open, int close) {
        return CreateClinicWorkingHoursDTO.builder()
                .dayOfWeek(dayOfWeek)
                .openTime(LocalTime.of(open, 0))
                .closeTime(LocalTime.of(close, 0))
                .isOpen(true)
                .build();
    }

    private static List<CreateClinicWorkingHoursDTO> one(CreateClinicWorkingHoursDTO dto) {
        List<CreateClinicWorkingHoursDTO> list = new ArrayList<>();
        list.add(dto);
        return list;
    }

    @Test
    void validate_acceptsDayNamesAndIsoNumbers() {
        List<CreateClinicWorkingHoursDTO> dtos = new ArrayList<>();
        dtos.add(day("MONDAY", 8, 18));
        dtos.add(day("SUNDAY", 8, 12));
        dtos.add(day("3", 9, 17));

        assertThatCode(() -> ClinicWorkingHoursRequestValidator.validate(dtos)).doesNotThrowAnyException();
    }

    @Test
    void validate_rejectsUnknownDay() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day("FUNDAY", 8, 18))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("dayOfWeek");
    }

    @Test
    void validate_rejectsZeroAndEightAsNumericDays() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day("0", 8, 18))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day("8", 8, 18))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validate_rejectsLowercaseDayName() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day("monday", 8, 18))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validate_rejectsNullDay() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day(null, 8, 18))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validate_rejectsOpenTimeEqualToCloseTime() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day("MONDAY", 9, 9))))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("MONDAY");
    }

    @Test
    void validate_rejectsOpenTimeAfterCloseTime() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(day("TUESDAY", 18, 8))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validate_rejectsMissingTimes() {
        CreateClinicWorkingHoursDTO noOpen = CreateClinicWorkingHoursDTO.builder()
                .dayOfWeek("MONDAY").closeTime(LocalTime.of(18, 0)).isOpen(true).build();
        CreateClinicWorkingHoursDTO noClose = CreateClinicWorkingHoursDTO.builder()
                .dayOfWeek("MONDAY").openTime(LocalTime.of(8, 0)).isOpen(true).build();

        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(noOpen)))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(one(noClose)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validate_rejectsRepeatedDayEvenWhenWrittenDifferently() {
        List<CreateClinicWorkingHoursDTO> dtos = new ArrayList<>();
        dtos.add(day("MONDAY", 8, 18));
        dtos.add(day("1", 9, 17));

        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(dtos))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("repeated");
    }

    @Test
    void validate_rejectsNullListAndNullEntry() {
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(null))
                .isInstanceOf(BadRequestException.class);

        List<CreateClinicWorkingHoursDTO> withNull = new ArrayList<>();
        withNull.add(null);
        assertThatThrownBy(() -> ClinicWorkingHoursRequestValidator.validate(withNull))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validate_emptyListIsAccepted() {
        assertThatCode(() -> ClinicWorkingHoursRequestValidator.validate(List.of())).doesNotThrowAnyException();
    }
}
