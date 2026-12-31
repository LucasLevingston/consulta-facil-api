package com.saudefacil.application.service.clinic;

import com.saudefacil.api.dto.schedule.ClinicWorkingHoursResponseDTO;
import com.saudefacil.api.dto.schedule.CreateClinicWorkingHoursDTO;
import com.saudefacil.core.exception.BadRequestException;
import com.saudefacil.core.exception.ResourceNotFoundException;
import com.saudefacil.domain.entity.Clinic;
import com.saudefacil.domain.entity.ClinicWorkingHours;
import com.saudefacil.domain.entity.User;
import com.saudefacil.domain.port.out.clinic.ClinicRepositoryPort;
import com.saudefacil.domain.port.out.clinic.ClinicWorkingHoursRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClinicWorkingHoursServiceTest {

    @Mock
    private ClinicWorkingHoursRepositoryPort workingHoursRepository;

    @Mock
    private ClinicRepositoryPort clinicRepository;

    private ClinicWorkingHoursService service;
    private Clinic testClinic;
    private User clinicOwner;

    @BeforeEach
    void setUp() {
        service = new ClinicWorkingHoursService(workingHoursRepository, clinicRepository);

        clinicOwner = User.builder()
                .id("owner-1")
                .email("owner@example.com")
                .name("Clinic Owner")
                .build();

        testClinic = Clinic.builder()
                .id("clinic-1")
                .name("Test Clinic")
                .owner(clinicOwner)
                .build();
    }

    @Test
    void getClinicWorkingHours_returnsListOfWorkingHours() {
        ClinicWorkingHours monday = ClinicWorkingHours.builder()
                .id("wh-1")
                .clinic(testClinic)
                .dayOfWeek("MONDAY")
                .openTime(LocalTime.of(8, 0))
                .closeTime(LocalTime.of(17, 0))
                .isOpen(true)
                .build();

        ClinicWorkingHours tuesday = ClinicWorkingHours.builder()
                .id("wh-2")
                .clinic(testClinic)
                .dayOfWeek("TUESDAY")
                .openTime(LocalTime.of(8, 0))
                .closeTime(LocalTime.of(17, 0))
                .isOpen(true)
                .build();

        when(workingHoursRepository.findByClinicId("clinic-1"))
                .thenReturn(List.of(monday, tuesday));

        List<ClinicWorkingHoursResponseDTO> result = service.getClinicWorkingHours("clinic-1");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getDayOfWeek()).isEqualTo("MONDAY");
        assertThat(result.get(1).getDayOfWeek()).isEqualTo("TUESDAY");

        verify(workingHoursRepository).findByClinicId("clinic-1");
    }

    @Test
    void getClinicWorkingHours_returnsEmptyList_whenNoWorkingHours() {
        when(workingHoursRepository.findByClinicId("clinic-1"))
                .thenReturn(Collections.emptyList());

        List<ClinicWorkingHoursResponseDTO> result = service.getClinicWorkingHours("clinic-1");

        assertThat(result).isEmpty();
    }

    @Test
    void getClinicWorkingHours_mapsDTOFieldsCorrectly() {
        ClinicWorkingHours wh = ClinicWorkingHours.builder()
                .id("wh-1")
                .clinic(testClinic)
                .dayOfWeek("MONDAY")
                .openTime(LocalTime.of(8, 30))
                .closeTime(LocalTime.of(18, 15))
                .isOpen(true)
                .build();

        when(workingHoursRepository.findByClinicId("clinic-1"))
                .thenReturn(List.of(wh));

        List<ClinicWorkingHoursResponseDTO> result = service.getClinicWorkingHours("clinic-1");

        ClinicWorkingHoursResponseDTO dto = result.get(0);
        assertThat(dto.getId()).isEqualTo("wh-1");
        assertThat(dto.getClinicId()).isEqualTo("clinic-1");
        assertThat(dto.getDayOfWeek()).isEqualTo("MONDAY");
        assertThat(dto.getOpenTime()).isEqualTo(LocalTime.of(8, 30));
        assertThat(dto.getCloseTime()).isEqualTo(LocalTime.of(18, 15));
        assertThat(dto.getIsOpen()).isTrue();
    }

    @Test
    void getWorkingHours_delegatesToGetClinicWorkingHours() {
        ClinicWorkingHours wh = ClinicWorkingHours.builder()
                .id("wh-1")
                .clinic(testClinic)
                .dayOfWeek("MONDAY")
                .openTime(LocalTime.of(8, 0))
                .closeTime(LocalTime.of(17, 0))
                .isOpen(true)
                .build();

        when(workingHoursRepository.findByClinicId("clinic-1"))
                .thenReturn(List.of(wh));

        List<ClinicWorkingHoursResponseDTO> result = service.getWorkingHours("clinic-1");

        assertThat(result).hasSize(1);
        verify(workingHoursRepository).findByClinicId("clinic-1");
    }

    @Test
    void saveWorkingHours_delegatesToSaveClinicWorkingHours() {
        when(clinicRepository.findById("clinic-1"))
                .thenReturn(Optional.of(testClinic));
        when(workingHoursRepository.findByClinicIdAndDayOfWeek("clinic-1", "MONDAY"))
                .thenReturn(Optional.empty());

        ClinicWorkingHours wh = ClinicWorkingHours.builder()
                .id("wh-1")
                .clinic(testClinic)
                .dayOfWeek("MONDAY")
                .openTime(LocalTime.of(8, 0))
                .closeTime(LocalTime.of(17, 0))
                .isOpen(true)
                .build();

        when(workingHoursRepository.save(any(ClinicWorkingHours.class)))
                .thenReturn(wh);

        List<CreateClinicWorkingHoursDTO> dtos = List.of(
                CreateClinicWorkingHoursDTO.builder()
                        .dayOfWeek("MONDAY")
                        .openTime(LocalTime.of(8, 0))
                        .closeTime(LocalTime.of(17, 0))
                        .isOpen(true)
                        .build());

        List<ClinicWorkingHoursResponseDTO> result = service.saveWorkingHours("clinic-1", "owner-1", dtos);

        assertThat(result).hasSize(1);
    }
}
