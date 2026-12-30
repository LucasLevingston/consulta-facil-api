package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.schedule.CreateClinicWorkingHoursDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicWorkingHoursRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicWorkingHoursSaveValidationTest {

    @Mock
    private ClinicWorkingHoursRepositoryPort workingHoursRepository;

    @Mock
    private ClinicRepositoryPort clinicRepository;

    private ClinicWorkingHoursService service;

    @BeforeEach
    void setUp() {
        service = new ClinicWorkingHoursService(workingHoursRepository, clinicRepository);

        User owner = User.builder().id("owner-1").email("owner@example.com").name("Owner").build();
        Clinic clinic = Clinic.builder().id("clinic-1").name("Clinic").owner(owner).build();
        when(clinicRepository.findById("clinic-1")).thenReturn(Optional.of(clinic));
    }

    private static CreateClinicWorkingHoursDTO day(String dayOfWeek, int open, int close) {
        return CreateClinicWorkingHoursDTO.builder()
                .dayOfWeek(dayOfWeek)
                .openTime(LocalTime.of(open, 0))
                .closeTime(LocalTime.of(close, 0))
                .isOpen(true)
                .build();
    }

    @Test
    void save_closeNotAfterOpen_returns400AndWritesNothing() {
        List<CreateClinicWorkingHoursDTO> dtos = new ArrayList<>();
        dtos.add(day("MONDAY", 8, 18));
        dtos.add(day("TUESDAY", 18, 8));

        assertThatThrownBy(() -> service.saveClinicWorkingHours("clinic-1", "owner-1", dtos))
                .isInstanceOf(BadRequestException.class);

        verify(workingHoursRepository, never()).save(any());
    }

    @Test
    void save_unknownDay_returns400AndWritesNothing() {
        List<CreateClinicWorkingHoursDTO> dtos = new ArrayList<>();
        dtos.add(day("MONDAY", 8, 18));
        dtos.add(day("FUNDAY", 8, 18));

        assertThatThrownBy(() -> service.saveWorkingHours("clinic-1", "owner-1", dtos))
                .isInstanceOf(BadRequestException.class);

        verify(workingHoursRepository, never()).save(any());
    }

    @Test
    void save_nullList_returns400() {
        assertThatThrownBy(() -> service.saveWorkingHours("clinic-1", "owner-1", null))
                .isInstanceOf(BadRequestException.class);

        verify(workingHoursRepository, never()).save(any());
    }

    @Test
    void save_nullEntry_returns400InsteadOfNullPointer() {
        List<CreateClinicWorkingHoursDTO> dtos = new ArrayList<>();
        dtos.add(null);

        assertThatThrownBy(() -> service.saveWorkingHours("clinic-1", "owner-1", dtos))
                .isInstanceOf(BadRequestException.class);

        verify(workingHoursRepository, never()).save(any());
    }
}
